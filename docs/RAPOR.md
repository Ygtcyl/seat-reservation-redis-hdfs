# CRUD işlemleri: ne zaman, hangisi, neden

Strateji: **Cache-Aside**. Gerçek veri (source of truth) PostgreSQL'dedir, Redis yalnızca okuma hızlandırıcıdır. Tüm kayıtların ömrü 10 dakikadır (TTL).

| İşlem | PostgreSQL | Redis | Neden |
|---|---|---|---|
| Okuma (rezervasyon listesi, yer listesi) | Önbellekte yoksa | Önce burada aranır, yoksa PostgreSQL sonucu buraya yazılır | Okuma çok, JOIN'li sorgu pahalı |
| Ekleme (rezervasyon, yer) | Yazılır | Yeni kayıt konur, liste önbelleği silinir | Eski liste yeni kaydı içermediği için yanlış olurdu |
| Güncelleme (iptal, uzatma, yer düzenleme) | Yazılır | Kayıt güncellenir, liste silinir. Yer değişirse rezervasyon önbellekleri de silinir | Rezervasyon listesi yer bilgisini içerir, tutarlılık gerekir |
| Silme | Silinir | İlgili önbellekler silinir | Silinen veri görünmemeli |
| Fotoğraf yükleme / okuma | Dokunulmaz | Kullanılmaz | İkili dosya veritabanını şişirmesin diye HDFS'te durur |

## İş kuralları
- Bir yer, aynı tarihte yalnızca bir geçerli (`is_reserved = true`) rezervasyona sahip olabilir.
- Bir öğrencinin aynı tarihte yalnızca bir geçerli rezervasyonu olabilir.
- Süre 1 ile 8 saat arasındadır. Uzatma her seferinde 1 saat ekler.
- İptal kaydı silmez, `is_reserved` değerini `false` yapar. Kayıt geçmişte iptal edildi olarak görünür.
- Rezervasyonu olan yer silinemez.

## Notlar
- Redis'e entity yerine düz DTO yazılır (LAZY proxy serileştirilemez).
- Aynı yere aynı anda gelen iki rezervasyon isteği `PESSIMISTIC_WRITE` satır kilidiyle sıraya girer, yalnızca biri başarılı olur.
- Yer fotoğrafları HDFS'te `/swe307/places/place-{id}.{uzantı}` adıyla durur. Veritabanında fotoğraf için sütun yoktur, dosya yer `id`'sinden bulunur.
- Yer silinirken fotoğraf, veritabanı işlemi başarıyla commit edildikten sonra HDFS'ten silinir.
