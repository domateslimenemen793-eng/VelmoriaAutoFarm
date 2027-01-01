LAND OF VELMORIA FARM v1.11 - Android Studio Proje Taslağı

v1.10 -> v1.11 Geliştirmeleri ve Test Notları:
- Ayar Kalıcılığı (SharedPreferences): Tüm koordinatlar, aralıklar, seçilen bölge profili ve anahtarlar kaydedilir ve uygulama açılışında otomatik yüklenir.
- Yüzen Menü X Butonu Sabitlemesi: X kapatma düğmesi HorizontalScrollView dışına taşındı; menüde kaydırma olsa bile her zaman sağ kenarda görünür kalır.
- Canlı Sayaçlar: Ulti (#1, #2...) ve Pot (#1, #2...) gerçek dispatchGesture dönüşüne göre sayılır.
- Geliştirilmiş Hedef Algılama: Sıcak/uyarı renklerinin yanında mor/magenta tonlu hedef göstergelerini de kontrol eder.
- Otomatik Statik Testler: XML doğrulaması, R.id eşleşme testi, Manifest sınıf doğrulaması ve parantez dengesi kontrolleri geçti.
