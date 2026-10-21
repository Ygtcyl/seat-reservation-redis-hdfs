# SWE 307 Big Data, Project 2: Çalışma Yeri Rezervasyon Sistemi

Öğrencilerin kütüphane ve fakülte odalarındaki çalışma yerlerini (koltuk) rezerve ettiği bir bilgi sistemi.
Proje; Redis ile önbellekleme, Hadoop HDFS ile dosya depolama ve yerel bir LLM (Ollama, llama3.2) ile sohbet özelliğini gösterir.

**Teknolojiler:** Java 17, Spring Boot 3, Gradle, PostgreSQL, Redis, Hadoop HDFS, Ollama, React (Vite), Nginx

```
Tarayıcı -> Nginx(80) -> Tomcat / Spring Boot(8080) -> PostgreSQL(5432)  ilişkisel veri
                                                    -> Redis(6379)       önbellek
                                                    -> HDFS(9000)        yer fotoğrafları
                                                    -> Ollama(11434)     sohbet
```

## Veri modeli
| Tablo | Sütunlar |
|---|---|
| `student` | `id`, `name`, `department` |
| `place` | `id`, `building`, `floor`, `room`, `seat` |
| `reservation` | `id`, `date`, `duration`, `is_reserved`, `student_id`, `place_id` |

Rezervasyon listesi `reservation`, `student` ve `place` tablolarının JOIN'i ile üretilir. CRUD stratejisi için `docs/RAPOR.md` dosyasına bakın.

## Sayfalar
Rezervasyonlar (JOIN'li liste), Yerler (CRUD ve fotoğraf yükleme), Sohbet (Ollama), Sistem (Redis ve HDFS kanıtları).

## Çalıştırma
PostgreSQL (`swe307_project2` veritabanı), Redis, tek düğümlü HDFS (`localhost:9000`) ve Ollama (`ollama pull llama3.2`) çalışıyor olmalıdır.
```
./gradlew bootRun                                  # arka uç, http://localhost:8080 (şifre: DB_PASSWORD ortam değişkeni)
cd frontend && npm install && npm run dev          # arayüz, http://localhost:5173
```
Veritabanında eski bir şema varsa (kitap/kategori tabloları) önce temizleyin: `DROP SCHEMA public CASCADE; CREATE SCHEMA public;`
