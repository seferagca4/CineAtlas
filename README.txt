CINEATLAS — FİLM ARŞİVİ VE DEĞERLENDİRME SİSTEMİ
================================================

1. PROJE HAKKINDA
CineAtlas, film keşfetme ve kişisel film arşivi yönetimi uygulamasıdır.
Kullanıcılar kayıt olabilir, giriş yapabilir, filmleri arayabilir,
tür ve oyuncuya göre filtreleyebilir, favori ve izleme listesi
oluşturabilir, film puanlayabilir ve yorum yazabilir.
Admin rolü, film ekleme, düzenleme, silme ve kullanıcıları görüntüleme
işlemlerine erişebilir.

Teknolojiler: Java 17, Spring Boot, Spring MVC, Spring Data JPA,
Spring Security, Maven, PostgreSQL 16, HTML, CSS ve JavaScript.

2. DOSYALAR
- cineatlas-backend/ : Maven proje kaynak kodları ve web arayüzü
- CineAtlas_DB.backup : PostgreSQL Custom formatında teslim yedeği
- README.txt : Kurulum ve kullanım açıklaması

Veritabanı arşivinde 50 film, türler, oyuncular ve film ilişkileri
bulunur. Teslim yedeğinde kişisel kullanıcı kayıtları, favoriler,
izleme listeleri ve yorum verileri bulunmaz. Film puanı alanları
kaynak arşivden gelmiş olabilir; aşağıda temiz başlangıç için
sıfırlama adımı verilmiştir.

3. GEREKSİNİMLER
- Java JDK 17
- PostgreSQL 16 ve pgAdmin 4
- IntelliJ IDEA (isteğe bağlı)
- Maven Wrapper için ilk çalıştırmada internet bağlantısı
- Afişleri ve fragman bağlantılarını açmak için internet bağlantısı

4. VERİTABANINI KURMA
Bu adımlar temiz bir kurulum içindir. Var olan kişisel veritabanını
silmek veya üzerine yazmak gerekmez.

a) PostgreSQL'de cineatlas_db adında boş bir veritabanı oluşturun.
   Aynı isimde dolu bir veritabanı varsa farklı bir ad kullanın ve
   application.properties dosyasındaki URL'yi buna göre değiştirin.
b) pgAdmin'de oluşturduğunuz boş veritabanına sağ tıklayın, Restore
   seçeneğini açın. Custom formatındaki CineAtlas_DB.backup dosyasını
   seçerek geri yükleyin. Gerekirse owner ve privileges seçeneklerini
   geri yüklemede hariç tutun.
c) Query Tool'da aşağıdaki sorgu ile film sayısını kontrol edin:
   SELECT COUNT(*) FROM movies;
   Beklenen sonuç: 50.
d) Yorum geçmişi teslim yedeğinden çıkarıldığı için, temiz kurulumdaki
   puan sayaçlarını gerçek yorumlarla uyumlu başlatmak isterseniz
   (yalnızca bu yeni, boş yorumlu teslim veritabanında):
   UPDATE movies SET average_rating = 0, rating_count = 0;

5. BACKEND'İ ÇALIŞTIRMA
cineatlas-backend/src/main/resources/application.properties içinde
PostgreSQL bağlantı URL'si ve kullanıcı adının kendi kurulumunuza uygun
olduğunu kontrol edin. DB_PASSWORD ortam değişkenini kendi PostgreSQL
şifreniz olarak tanımlayın. Şifreyi teslim kaynak koduna yazmayın.

Windows PowerShell'de cineatlas-backend klasörünü açıp:
   $pw = Read-Host "PostgreSQL sifresi" -AsSecureString
   $env:DB_PASSWORD = ([System.Net.NetworkCredential]::new("", $pw)).Password
   .\mvnw.cmd spring-boot:run

Alternatif olarak IntelliJ IDEA'da pom.xml dosyasını Maven projesi
olarak açın, JDK 17 seçin, Run Configuration içinde DB_PASSWORD
ortam değişkenini tanımlayın ve CineatlasBackendApplication
sınıfını çalıştırın.

Tarayıcıda şu adresi açın:
   http://localhost:8080

6. İLK HESAP VE ADMIN
Teslim yedeğinde kişisel hesaplar bulunmadığından kullanıcıları
site üzerinden Kayıt ol seçeneğiyle oluşturun.
Normal kullanıcı filmleri inceleyebilir ve kişisel listelerini yönetebilir.

Yalnızca kendi yerel demo veritabanınızda yönetici testi yapmak için
site üzerinden ayrı bir demo hesabı (ör. demo_admin) oluşturup çıkış
yapın. pgAdmin Query Tool'da aşağıdaki sorguyu çalıştırın:

   UPDATE users
   SET role_id = (
       SELECT role_id FROM roles WHERE role_name = 'ADMIN'
   )
   WHERE username = 'demo_admin';

Bu hesapla yeniden giriş yapıldığında Yönetim ve Kullanıcılar
sekmeleri görünmelidir. Admin şifresi kayıt sırasında belirlenir;
teslim dosyasında sabit bir admin şifresi yoktur.

7. VERİTABANI MODELİ
movies, genres, actors, movie_genres, movie_actors, users, roles,
favorites, watchlist ve reviews tabloları kullanılır.
Film-tür ve film-oyuncu çoktan çoğa ilişkileri ara tablolarla kurulur.
Kullanıcıların rolü roles tablosu ile ilişkilidir.
Favori, izleme listesi ve yorum kayıtları kullanıcı ve film
kimliklerine bağlıdır.

8. DEMO VE KONTROL
- Film arama, yıl ve puana göre sıralama
- Tür veya oyuncu üzerinden ilgili filmleri listeleme
- Film detayları, afiş ve harici fragman bağlantısı
- Kayıt, giriş, favori, izleme listesi, puanlama ve yorum
- Admin ile film ekleme, düzenleme ve silme; kullanıcı listesi
- Normal kullanıcı ile admin panelinin görünmediğini doğrulama

Not: Harici afiş ve fragman adreslerinin erişilebilirliği internet
bağlantısına ve ilgili hizmetin durumuna bağlıdır. Uygulama yerel
geliştirme/ders projesi amacıyla kullanılır; internet üzerinden
yayına alınması için ek güvenlik ve dağıtım ayarları gerekir.
