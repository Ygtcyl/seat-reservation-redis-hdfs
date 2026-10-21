package com.swe307.project2.controller;

import com.swe307.project2.service.HdfsService;
import org.apache.hadoop.fs.FSDataInputStream;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * GET /api/places/{id}/photo : <img src> bu uca gelir, dosya HDFS'ten akıtılır. "X-Served-From: HDFS" başlığı kanıttır.
 * GET /api/hdfs/files        : HDFS'teki dosyaların listesi (sistem panelinde gösterilir).
 */
@RestController
@RequestMapping("/api")
public class PhotoController {

    private final HdfsService hdfs;

    public PhotoController(HdfsService hdfs) { this.hdfs = hdfs; }

    @GetMapping("/places/{id}/photo")
    public ResponseEntity<InputStreamResource> photo(@PathVariable Long id) {
        try {
            String name = hdfs.findPlacePhoto(id);
            if (name == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Bu yerin HDFS'te fotoğrafı yok: " + id);
            }
            FSDataInputStream in = hdfs.open(name);
            return ResponseEntity.ok()
                    .contentType(typeOf(name))
                    .contentLength(hdfs.size(name))
                    .cacheControl(CacheControl.noCache())          // her seferinde HDFS'ten doğrulansın (güncel fotoğraf)
                    .header("X-Served-From", "HDFS")
                    .header("X-HDFS-File", name)
                    .body(new InputStreamResource(in));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "HDFS okuma hatası: " + e.getMessage());
        }
    }

    @GetMapping("/hdfs/files")
    public List<Map<String, Object>> files() {
        try {
            return hdfs.list();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "HDFS okuma hatası: " + e.getMessage());
        }
    }

    private static MediaType typeOf(String name) {
        String n = name.toLowerCase();
        if (n.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (n.endsWith(".gif")) return MediaType.IMAGE_GIF;
        if (n.endsWith(".webp")) return MediaType.parseMediaType("image/webp");
        return MediaType.IMAGE_JPEG;
    }
}
