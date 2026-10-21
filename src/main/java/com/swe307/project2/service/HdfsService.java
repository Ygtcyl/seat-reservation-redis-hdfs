package com.swe307.project2.service;

import jakarta.annotation.PreDestroy;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FSDataInputStream;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * HDFS ile dosya yükleme / okuma / silme servisi. Yer (place) fotoğrafları burada saklanır.
 *
 * ===================== HDFS ÇALIŞMA PRENSİBİ =====================
 *  - NameNode  (hdfs://localhost:9000): Dosya SİSTEMİNİN METADATA'sını tutar
 *    (dosya adı, klasör ağacı, hangi blok hangi DataNode'da). İçeriği tutmaz.
 *  - DataNode  : Dosyanın GERÇEK baytlarını "blok"lar (varsayılan 128 MB) halinde saklar.
 *  - Yazma (upload): İstemci önce NameNode'dan "bu dosya için hangi DataNode'lar?" diye sorar,
 *    sonra veriyi doğrudan DataNode'a akıtır (fs.create).
 *  - Okuma (download): İstemci NameNode'dan blok konumlarını öğrenir, veriyi DataNode'dan
 *    okur (fs.open).
 *  - Replikasyon: Her blok 'dfs.replication' kadar kopyalanır (tek node'da 1).
 *  - Böylece büyük ikili veri (BLOB) PostgreSQL'i şişirmez.
 * ==================================================================
 */
@Service
public class HdfsService {

    private static final Logger log = LoggerFactory.getLogger(HdfsService.class);
    private static final Pattern PLACE_FILE = Pattern.compile("^place-(\\d+)\\..+$");

    private final String hdfsUri;
    private final String hdfsUser;
    private final String photoDir;

    private FileSystem fs;   // tembel (lazy) açılır: HDFS kapalıyken uygulama yine de ayağa kalkar

    public HdfsService(@Value("${hdfs.uri}") String hdfsUri,
                       @Value("${hdfs.user}") String hdfsUser,
                       @Value("${hdfs.photo-dir}") String photoDir) {
        this.hdfsUri = hdfsUri;
        this.hdfsUser = hdfsUser;
        this.photoDir = photoDir;
    }

    /** HDFS bağlantısını (FileSystem) ilk ihtiyaçta kurar. */
    private synchronized FileSystem fs() throws IOException {
        if (fs == null) {
            Configuration conf = new Configuration();
            conf.set("fs.defaultFS", hdfsUri);
            conf.set("fs.hdfs.impl", "org.apache.hadoop.hdfs.DistributedFileSystem");
            conf.set("dfs.replication", "1");                         // tek node'lu küme
            conf.setBoolean("dfs.client.use.datanode.hostname", true); // DataNode'a hostname ile bağlan
            try {
                // 3. parametre: HDFS'te hangi kullanıcı adıyla işlem yapılacağı (izin hatalarını önler)
                fs = FileSystem.get(URI.create(hdfsUri), conf, hdfsUser);
                fs.mkdirs(new Path(photoDir));
                log.info("HDFS bağlantısı kuruldu: {} (dizin: {})", hdfsUri, photoDir);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("HDFS bağlantısı kesildi", e);
            }
        }
        return fs;
    }

    private Path pathOf(String fileName) {
        return new Path(photoDir, fileName);
    }

    /** UPLOAD: Akışı HDFS'e yazar. overwrite=true -> aynı ad varsa üzerine yazar. */
    public void upload(String fileName, InputStream in) throws IOException {
        try (OutputStream out = fs().create(pathOf(fileName), true)) {
            in.transferTo(out);   // baytlar DataNode'a boru hattı (pipeline) ile akar
        }
        log.info("HDFS'e yüklendi: {}", pathOf(fileName));
    }

    /** READ: HDFS'ten okuma akışı döner. Çağıran taraf akışı kapatmalıdır. */
    public FSDataInputStream open(String fileName) throws IOException {
        log.info("HDFS'ten okunuyor: {}", pathOf(fileName));
        return fs().open(pathOf(fileName));
    }

    public long size(String fileName) throws IOException {
        return fs().getFileStatus(pathOf(fileName)).getLen();
    }

    /** Yerin fotoğrafı: place-{id}.* kalıbına uyan dosyanın adı, yoksa null. */
    public String findPlacePhoto(Long placeId) throws IOException {
        FileStatus[] hits = fs().globStatus(pathOf("place-" + placeId + ".*"));
        if (hits == null) return null;
        for (FileStatus st : hits) {
            if (st.isFile()) return st.getPath().getName();
        }
        return null;
    }

    /** Yer fotoğrafını kaydeder; farklı uzantılı eski fotoğraf varsa silinir. */
    public String savePlacePhoto(Long placeId, String ext, InputStream in) throws IOException {
        String old = findPlacePhoto(placeId);
        String name = "place-" + placeId + "." + ext;
        upload(name, in);
        if (old != null && !old.equals(name)) delete(old);
        return name;
    }

    /** DELETE: Dosyayı HDFS'ten siler. Hata olsa bile iş akışını bozmaz (sadece loglar). */
    public void delete(String fileName) {
        if (fileName == null || fileName.isBlank()) return;
        try {
            fs().delete(pathOf(fileName), false);
            log.info("HDFS'ten silindi: {}", pathOf(fileName));
        } catch (IOException e) {
            log.warn("HDFS silme hatası: {}", e.getMessage());
        }
    }

    public void deletePlacePhoto(Long placeId) {
        try {
            delete(findPlacePhoto(placeId));
        } catch (IOException e) {
            log.warn("HDFS silme hatası: {}", e.getMessage());
        }
    }

    /** HDFS'teki fotoğrafları listeler (sunumda "dosyalar gerçekten HDFS'te" kanıtı). */
    public List<Map<String, Object>> list() throws IOException {
        FileStatus[] all = fs().listStatus(new Path(photoDir));
        List<Map<String, Object>> out = new ArrayList<>();
        Arrays.sort(all, Comparator.comparingLong(FileStatus::getModificationTime).reversed());
        for (FileStatus st : all) {
            if (!st.isFile()) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            String name = st.getPath().getName();
            Matcher pm = PLACE_FILE.matcher(name);
            m.put("name", name);
            m.put("placeId", pm.matches() ? Long.valueOf(pm.group(1)) : null);
            m.put("path", st.getPath().toUri().getPath());
            m.put("size", st.getLen());
            m.put("replication", st.getReplication());
            m.put("blockSize", st.getBlockSize());
            m.put("modified", st.getModificationTime());
            out.add(m);
        }
        return out;
    }

    @PreDestroy
    public void close() {
        try {
            if (fs != null) fs.close();
        } catch (IOException ignored) {
        }
    }
}
