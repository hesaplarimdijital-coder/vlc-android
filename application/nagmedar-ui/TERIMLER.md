# Nağmedar terim sözlüğü

Yeni arayüzün (`nagmedar-ui`) ve Nağmedar'ın klasik arayüze eklediği metinler Türkçe ve
İngilizce olarak bu sözlüğe göre yazılır (S-1501). Her metin iki dilde birlikte eklenir:
`src/main/res/values/strings.xml` (İngilizce) ve `src/main/res/values-tr/strings.xml` (Türkçe).

Sözlüğü testler denetler:

- `GlossaryTest`, aşağıdaki tablonun **Kullanmayın** ve **Avoid** sütunlarındaki karşılıkları
  metinlerde arar; biri bulunursa kırılır. Aranan, sözcüğün başıdır: “kitaplık” “kitaplığı”nı,
  “kuyruk” “kuyruğa”yı da yakalar. Büyük-küçük harf ve Türkçe harfler gözetilmez.
- `StringsTest`, iki dilin aynı anahtarlara ve aynı biçim yer tutucularına (`%1$s`, `%d`)
  sahip olduğunu ve aşağıdaki yazım kurallarından “(test)” ile işaretlenenleri denetler.
- `HardcodedTextTest`, kodda kullanıcıya görünen sabit metin (ve Türkçe harfli dizgi)
  kalmadığını, çeviri metninin kodda büyütülüp küçültülmediğini denetler.

## Terimler

| Türkçe | English | Kullanmayın | Avoid | Not |
|---|---|---|---|---|
| kütüphane | library | kitaplık, arşiv | collection | Medya kütüphanesi de yazılım kütüphanesi de (Hakkında) aynı sözcük |
| bölüm | episode | | | Adlardan tanınır: S01E02, 1x02, “1. Sezon 2. Bölüm” |
| sezon | season | | | |
| parça | track | şarkı | song | Müzikte tek öğe; arama kutusunda da “parça” |
| söz | lyrics | | | “Söz ve LRC”, “kapak, söz, altyazı” |
| kapak | cover | kapak resmi | artwork | Albümün kapağı: dosyanın etiketlerinden, klasöründen, Cover Art Archive'dan ya da elle seçilen; “Kapağı değiştir…”, “Kapağı yeniden ara” |
| zamanlı söz, düz söz | synced lyrics, plain lyrics | senkron söz | | Satırları LRC ya da SYLT ile zamanlanmış söz çalarken izlenir; düz söz zamansızdır. Sırayla dosyanın etiketlerinden, yanındaki .lrc dosyasından, LRCLIB'den (Ayarlar › Sözler) |
| damga, damgalamak | stamp | mühür | | Söz düzenleyicide (Düzenle / Zamanla) bir satırın ya da sözcüğün başladığı an: Enter parçanın o anki yerini satıra damgalar, Geri tuşu son damgayı geri alır; “3 / 12 satır damgalandı” |
| yan dosya | sidecar file | | | Parçayla aynı adlı .lrc dosyası, parçanın klasöründe; düzenleyici sözleri “Dosyanın yanına (.lrc)” ya da “Etikete” yazar, önceki sözler hiç silinmez |
| sanatçı | artist | | | |
| albüm | album | | | |
| Yer aldığı albümler | Appears on | konuk olduğu albümler | featured on | Sanatçının sayfasında (1.6.0) başka bir adla kayıtlı albümlerden, bir parçasında sanatçının adı geçenler: “A feat. B”, “A & B” ya da derlemedeki kendi parçası |
| Albüme git, Sanatçıya git | Go to the album, Go to the artist | | | Parçanın ve albümün menüsünde (1.6.0) |
| çalma listesi | playlist | oynatma listesi, oynatma listeleri | | Kısa yerlerde “liste”: “Yeni liste”, “Listeye ekle…”, “Listeden kaldır” |
| içe aktarmak, dışa aktarmak | import, export | | | Dosyadan okumak, dosyaya yazmak: çalma listeleri (M3U, M3U8, PLS, XSPF), kısayollar, cihaz profilleri |
| Sıradaki | Up next | kuyruk, oynatma sırası | play queue | Sıradaki parçaların paneli ve onu açan kısayol (Ctrl+L) |
| sıra | queue | | | “Sıraya ekle”, “Sıradan kaldır”; “Add to queue”, “Remove from the queue” |
| … çalınıyor | playing from … | kuyruktan | | Telefon oynatıcısının üst satırı, çalanın nereden geldiği, altında adı: “Albümden çalınıyor”, “Sanatçıdan çalınıyor”, “Çalma listesinden çalınıyor”; liste başladıktan sonra sıraya eklenen parça için “Sıradan çalınıyor” (“Playing from the queue”); bilinmiyorsa “Şimdi çalıyor”. 1.6.0: bölümde “Podcastten çalınıyor”; ad, çalınan yerin sayfasını açar |
| Bölüm notları | Episode notes | | | 1.6.0: telefonun oynatıcısında, bölüm çalarken bölümün sayfasını açan düğme; sayfadaki sekmesi “Notlar” |
| Hemen sonra oynat | Play next | sonra çal | | Seçileni çalanın hemen arkasına koyar; “Sıraya ekle” en sona |
| oynat | play | | | “Çal” yalnızca müziğe özgü yerlerde: “Şimdi çalıyor”, “Son çalınan müzik”, “Test sesini çal” |
| oynatıcı | player | | | |
| A-B tekrarı | A-B loop | | A-B repeat | A noktası, B noktası; düğmesi sırayla A’yı, B’yi koyar, sonra kapatır |
| tam ekran | fullscreen | | | “Tam ekrandan çık” / “Exit fullscreen” |
| altyazı | subtitle | alt yazı | caption | Tek sözcük |
| kodlama | encoding | karakter seti, kod sayfası | charset | Bir metin dosyasının (söz dosyası) karakter seti: UTF-8, Türkçe · Windows-1254 |
| kare hızı | frame rate | | framerate | Filmin ve altyazının hızı (23,976 · 24 · 25 · 29,97 · 30 kare/sn); ekranın hızı “yenileme hızı” |
| bayt sırası işareti | byte order mark | | | Kısaca BOM; yeni altyazı dosyasının başına yazılır ya da yazılmaz (UTF-8 dosyalar işaretsiz de okunur) |
| sağlama toplamı | checksum | | hash | İndirilen dosyanın doğru geldiğini gösteren özet (SHA-256); “parmak izi” OpenSubtitles'ın dosya kimliğidir |
| ekran yönü | screen orientation | | | Otomatik, Yatay, Dikey, Ters yatay |
| ses izi | audio track | ses parçası | sound track | Videodaki ses; müzikteki “parça”dan ayrı |
| altyazı izi | subtitle track | altyazı parçası | | Videonun içindeki bir altyazı akışı (dili, adı, biçimi); müzikteki “parça”dan ayrı |
| ses düzeyi | volume | ses seviyesi, ses yüksekliği | | Düğmede “Sesi kapat” / “Sesi aç”; kısayolda “Sessiz”. Algılanan ses (loudness) başka bir şeydir: gürlük |
| klasör | folder | dizin | | İnternet radyolarının listesi “radyo rehberi” (radio directory) |
| paylaşmak | share | | | Bir medyanın dosyasını sistemin paylaşma sayfasıyla başka bir uygulamaya vermek: öğe menüsünde ve seçim çubuğunda “Paylaş…”; seçilenler birlikte gider |
| dosyada göstermek | show in folder | | | Bir medyanın dosyasını klasöründe, seçili olarak açmak: menüde “Dosyada göster”; Kaynaklar › Bu cihaz'da, oranın açamadığı bir klasördeyse sistemin dosyalar uygulamasında |
| cihaz | device | aygıt | | |
| harici disk | external drive | harici sürücü | external disk | |
| kaynak klasör | source folder | | | Müziğin gösterdiği klasör; Ayarlar › Kütüphane'den ya da “Klasör ekle” düğmesinden seçilir, alt klasörleri de kapsar. Hiç seçilmezse kütüphanedeki bütün müzik görünür: “Kütüphanenin tümü” |
| hariç tutmak | leave out | | | Bir bölümün klasörlerinden birini göstermemek: menüde “Hariç tut”, klasörün rozeti “Hariç” |
| ağ paylaşımı | network share | | | SMB, DLNA, WebDAV |
| uzaktan erişim | remote access | uzak erişim | | Ayarlar › Uzaktan erişim: bu ağdaki bir tarayıcıdan kütüphaneye bakmak, oynatmayı denetlemek, dosya göndermek; web sayfası bu cihazdaki sunucudan gelir, “VLC for Android” tabanlı olduğu Hakkında'da yazar |
| yerel ağ izni | local network access | | | Android 17'nin “Yakındaki cihazlar” grubundaki izni: Android 17'yi hedefleyen bir uygulama ev ağındaki cihazlara (Ağ sayfasındaki sunucular ve paylaşımlar, yayınlanan TV ya da hoparlör, uzaktan erişimi açan tarayıcı, evdeki bir radyo ya da podcast yayını) yalnızca bununla ulaşır. Gerektiği an sorulur; verilmezse sayfa nedenini söyler: “İzin ver”, Android artık sormuyorsa “Ayarları aç” |
| tek seferlik kod | one-time code | OTP, bir kerelik | OTP | Her yeni tarayıcıdan önce cihazın bildirimde gösterdiği 6 haneli, 60 sn geçerli kod; tarayıcı sayfasında “Tek seferlik uzaktan erişim parolası” da onu anar |
| akış | stream | | | “Ağ akışı aç…” |
| radyo rehberi | radio directory | radyo dizini | | Radio Browser: ada, ülkeye, türe (rehberin etiketi), dile, kodeğe göre aranan topluluk listesi; listedeki tek öğe “radyo”, İngilizcede “station”. 1.6.0: Radyo'nun Keşfet (Discover) sekmesi: “Popüler” (dünyada en çok dinlenenler), cihazın ülkesi, “Tür”, gerisi “Filtrele”de |
| oy vermek | to vote | | | Rehberde bir radyo için günde bir kez; “Bu radyoya oy ver” |
| sunucu | server | | | Kaynaklar › Ağ'da kayıtlı ya da bu ağda bulunan: SMB, FTP, SFTP, NFS, UPnP/DLNA, WebDAV; “Sunucu ekle…”, “Kayıtlı sunucular”, “Bu ağda” |
| oturum açmak | sign in | | log in, login | Sunucunun istediği kullanıcı adı ve parola; “Bu cihazda hatırla (şifreli)” seçiliyse Android Keystore'un anahtarıyla şifrelenip saklanır |
| parola | password | | passcode | Hiçbir adreste, kayıtta ya da günlükte açık yazılmaz |
| sertifika | certificate | | | Sunucunun güvenlik sertifikası (HTTPS, WebDAV); libVLC tanımadığı ya da değişen sertifikayı sorar: “Sertifikayı göster”, “24 saat kabul et”, “Kalıcı olarak kabul et”, “Vazgeç” |
| bağlantı noktası | port | | | Sunucu adresinin sayısı (1–65535); boşsa protokolün kendi noktası (SMB 445, FTP 21…) |
| yayınlamak | cast | yansıtma | renderer | Müziği aynı ağdaki bir Chromecast'e ya da DLNA cihazına (TV, alıcı, hoparlör) göndermek; gönderen libVLC'dir. “Yayınla…” (Ctrl+Shift+C), “Salon TV cihazına yayınlanıyor”, “Yayını durdur”; listede “Bu cihaz” yayını bitirir. VLC'nin klasik ayarı kendi adıyla anılır: “Kablosuz aktarım” |
| kısayol | shortcut | | hotkey, key binding | |
| kısayol kartı | shortcut card | kısayol listesi, kopya kâğıdı | cheat sheet | Bütün kısayolların menülerin sırasıyla, şu anki tuşlarıyla salt okunur listesi (Ctrl+/, Yardım menüsü, Ayarlar › Yardım); aranır, düz metin olarak paylaşılır. Tuşları değiştiren “Klavye kısayolları” düzenleyicisi (Ayarlar) ayrıdır; karttaki “Kısayolları düzenle…” oraya götürür |
| Tüm ayarlar | All settings | | | VLC'nin ayar sayfaları (Arayüz, Video, Altyazılar, Ses, Gelişmiş…) Nağmedar'ın tasarımında: Ayarlar › Hakkında'daki düğme, komut paleti. Sayfaların ve ayarların adları VLC'nin kendi çevirileridir; Nağmedar'ın bölümlerinde olanlar “Ayarlar › … bölümünde” diye oraya götürür. Yol “Ayarlar › Tüm ayarlar › Video › Oynatıcı denetimleri” biçiminde yazılır |
| kullanıcı rehberi | user guide | kılavuz, yardım dosyası | manual, handbook | Uygulamanın içindeki, çevrimdışı okunan kısa ve görev odaklı bölümler (F1, Yardım menüsü, Ayarlar › Yardım, komut paleti); kısa yerlerde “Rehber”. Radyo rehberi (radio directory) başka şeydir. Metin `assets/guide/guide-tr.md` ve `guide-en.md`'de, iki dilde aynı bölümlerle; `{key:KısayolAdı}` işareti tuşları güncel tablodan yazar |
| tuş | key | | | |
| pencere | window | | | “Yeni pencerede aç” |
| kenar çubuğu | sidebar | yan çubuk, yan menü | side bar | |
| Müzik, Podcastler, Radyo, Çalma listeleri | Music, Podcasts, Radio, Playlists | | | 1.6.0: her sayfanın her cihazda tek adı var: alt çubukta, rayda, kenar çubuğunda, Android Auto'da ve sayfanın başlığında aynı (“Podcast” ya da “Müzikler” diye kısalmaz, uzamaz). “Podcast” tek bir yayının türüdür |
| Daha fazla (sayfa) | More (page) | | | Telefonun alt çubuğundaki “⋯” sekmesi (ve rayın girişi): çubukta olmayan sayfalar ve “Oynatma” (Sıradaki, Ekolayzer, Uyku zamanlayıcısı); 1.6.0'dan beri Kütüphane, Oynatma, Kaynaklar, Araçlar başlıkları altında iki sütunlu karolar, yalnızca adlarıyla; açılan her sayfa bunun üstüne açılır |
| Ara (sayfa) | Search (page) | | | 1.6.0: dokunmatikte tek arama: Sanatçılar, Albümler, Parçalar, Podcastler (abone olunanlar), Radyo (favoriler); komutlar “Komutlar” çipinin, arama sözdizimi ⓘ düğmesinin arkasında. Klavye ve fareyle Ctrl+K komut paletini açar |
| açıklama (ⓘ) | explanation | | | 1.6.0: ayarın satırında, adının yanındaki ⓘ; dokununca açıklaması yerinde açılır. Satırda adı, denetimi ve en çok kısa bir durum satırı durur |
| geri oku | back arrow | | | Bir sekmenin ilk sayfası olmayan her sayfada üst çubuğun solunda; Geri tuşuyla aynı şeyi yapar, sayfayı açan sayfaya döner. Ekran okuyucu “Geri” der |
| menü çubuğu | menu bar | | | |
| komut paleti | command palette | | | |
| ayarlar | settings | tercihler | preferences | Menü yolu: “Ayarlar › Ses” |
| seç, seçili | choose, select, selected | seçildi | pick | İngilizcede seçenek, dosya, klasör ve tuş için “Choose”; seçim kipine girmek ve “Select all” için “Select” |
| kaldır | remove | | | Listeden, sıradan, seçimden çıkarır; dosya silinmez. Dosya gerçekten silinecekse “sil” / “delete” |
| vazgeç | cancel | | | İletişim kutularında; süren bir işi (indirme) durdurmak için “İptal” |
| İzlemeye devam et | Continue watching | | | Raf başlığı; düğmede “Devam et” (Resume) |
| kaldığı yer | stopped at | | | |
| lisans | licence | | license | İngilizcede isim İngiliz yazımıyla; özel adlar olduğu gibi (aşağıda) |
| renk | colour | | color | İngilizce metinler İngiliz yazımıyla yazılır |
| favori | favourite | | favorite | |
| tanımak | recognise | | recognize | |
| analiz etmek | analyse | | analyze | |
| ya da | or | veya | | |
| özgür yazılım | free software | açık kaynak | open source | |
| katkıcı | contributor | | | |
| kapsayıcı | container | | | MKV, MP4 |
| bit hızı | bitrate | bit oranı | bit rate | Saniyedeki bit, kbps ya da Mbps ile: “320 kbps” |
| kayıpsız, kayıplı | lossless, lossy | | | Bir biçimin ya da dönüştürmenin niteliği: FLAC kayıpsız, Opus ve MP3 kayıplı |
| kare hızı | frame rate | | | |
| kayıp kare | dropped frames | | lost frames | Oynatıcının gösteremediği kareler: Bilgi sekmesinde ve Ayarlar › Performans'ta; hedef ≤ %0,1 |
| açılış | start-up | | startup | Uygulamanın açılıp ilk karesini çizmesi; soğuk açılış uygulama kapalıyken olur. Ayarlar'daki “Başlangıç” ise ne açılacağını seçer |
| yenileme hızı | refresh rate | tazeleme hızı | | Ekranın hızı, Hz ile: “120 Hz” |
| vurgu rengi | accent colour | | | |
| ön ayar | preset | | | “VLC”, “mpv” |
| efekt | effect | | | “Efektler ve filtreler” (Ctrl+E); oynatıcı panelinin sekmesi “Efektler” |
| ekolayzer | equaliser | eşitleyici | equalizer | VLC'nin ön ayarları kendi adlarıyla: “Düz”, “Güçlü bas”, “Büyük salon” |
| oynatıcının ekolayzeri | the player's equaliser | | | VLC'nin ekolayzeri: radyo, podcastler ve akışlar bununla çalar; açık ya da kapalı, VLC'nin ön ayarlarından biri ya da kullanıcının kendisininki (bir ön ayarın “Rock kopyası” gibi kopyası). Müzik motorununki DSP zinciridir |
| müzik motoru | music engine | ses motoru | audio engine | Nağmedar Ses Motoru'nun ayarlardaki adı; yerel müzik dosyalarını çalar, libVLC'ye dönülebilir |
| boşluksuz | gapless | | | Bir albümün parçaları arada boşluk ya da tık olmadan birbirini izler; “kesintisiz” ekranın yenileme hızı geçişi için kalır |
| çapraz geçiş | crossfade | | cross-fade | Sonraki parça çalanın sonunun üstüne girer; süresi saniyeyle, eğrisi “Eşit güç” ya da “Doğrusal” |
| DSP zinciri | DSP chain | efekt zinciri | effects chain | Ön kazanç → grafik ekolayzer → parametrik ekolayzer → kulaklık profili → sınırlayıcı; tek tuşla atlanır |
| atla | bypass | baypas | | DSP zincirinin tek tuşla devre dışı kalması: “Zinciri atla”; atlanınca çıkış bit-perfect kalır |
| ön kazanç | preamp | preamp, ön yükseltici | pre-amp | Zincirin başındaki dB kazancı; “Otomatik ön kazanç” en yüksek yükseltmeyi geri alır |
| sınırlayıcı | limiter | limiter, kısıtlayıcı | | Zincirin sonunda tepeleri eşiğin (dBFS) altında tutar; önden bakış süresi gecikmedir |
| kulaklık profili | headphone profile | | | AutoEq'nun ParametricEQ.txt biçiminde içe alınan düzeltme: kendi bantları ve ön kazancı |
| kırpılma | clipping | klip | | Tam ölçeği aşan örnekler; “Kırpılma göstergesi” sayar ve tepeyi dBFS olarak yazar |
| bant | band | | | Ekolayzerin bir bandı: merkez frekansı, kazancı (dB) ve Q'su; “tepe”, “alçak raf”, “yüksek raf”, “alçak geçiren”, “yüksek geçiren” |
| gürlük | loudness | | | Kulağın algıladığı ses, EBU R128'in ölçtüğü, LUFS ile; ses düzeyi (volume) değildir: “Gürlük taraması” albümleri ölçüp ReplayGain etiketlerini yazar |
| gerçek tepe | true peak | | inter-sample peak | Dört kat örneklenmiş tepe, dBTP; ReplayGain'in kırpılma önlemesi buna bakar |
| parça kazancı, albüm kazancı | track gain, album gain | | | ReplayGain'in iki kipi; “Albüm” albümü olmayan parçada parça kazancına düşer |
| parça tepesi, albüm tepesi | track peak, album peak | | | Dosyanın ReplayGain etiketlerindeki tepe: tam ölçek 1,000 ve dBFS olarak; ayrıntı panelinin etiketlerinde kazançların yanında, etiket yoksa “—” |
| hız | speed | tempo | tempo | Perde korunarak çalma hızı: 0,5–3×; motorun tempo aşaması, sesli kitap ve podcast için |
| perde | pitch | pitch | | Yarım ton olarak (−24…+24); hız korunarak değiştirilir |
| denge | balance | balans | | Sol ve sağ arasında; bir yan kısılır, öteki olduğu gibi kalır |
| tek kanal | mono | mono | | Tüm kanalların ortalaması her kanala; “Tek kanal” ayarı |
| DSD | DSD | | | Olduğu gibi; “DSD64”, “DSD128” hız adları; “DoP” (DSD over PCM) da olduğu gibi |
| sinyal yolu | signal path | | | Dosyadan çıkışa her aşama, biçimiyle; bit-perfect değilse ilk nedeni: “Neden: DSP zinciri” |
| çözücü | decoder | kod çözücü | | Müzik motorunda FFmpeg; örnekleri 64 bit kayan noktaya açar, DoP sözcüklerine dokunmaz |
| A/B testi | A/B test | | | Zincirle (A) zincirsizin (B), zincirin düzeyinde karşılaştırılması; A-B tekrarı başka şeydir. Kısayolu Alt+B |
| kör test | blind test | | | A/B testinde her turda X rastgele A ya da B olur; cevaplar testin sonunda açılır |
| dalga biçimi | waveform | dalga formu | | Müzik görünümünün zaman çizelgesi: her çubuk parçanın bir kesiti, tepesi soluk, gürlüğü koyu; tıklanınca oraya atlar |
| görselleştirici | visualiser | | visualizer | Çalanın çizimi: spektrum, VU metre ya da osiloskop; Ctrl+Shift+V tam ekranda açar. projectM bu sürümde yok |
| spektrum | spectrum | tayf | | Görselleştiricinin frekans çubukları, 25 Hz–20 kHz |
| VU metre | VU meter | ses ölçer | level meter | Sol ve sağ kanalın RMS'i ve tepesi, dBFS ile; tepede kırpılma işareti |
| osiloskop | scope | | oscilloscope | Dalganın kendisi, yükselen sıfır geçişinden. İngilizcesi 1.6.0'dan beri kısa: uzunu 360 dp'lik telefonda üç türün satırına sığmıyor |
| kodlayıcı | encoder | | | Dönüştürmede yazan taraf (Opus, LAME, AAC) |
| bit derinliği, örnekleme hızı | bit depth, sample rate | | | Kütüphanenin filtreleri ve sütunları: “24 bit”, “96 kHz”; teknik gösterim “24/96” iki dilde de noktalı |
| filtre, Filtrele | filter | süzgeç | | Müzik kütüphanesinin araç çubuğundaki düğme ve açtığı panel; başlıklar altında (Bit derinliği, Örnekleme hızı) seçilir, düğmede açık filtre bir noktayla görünür. 1.6.0: hızlı filtreler de panelde, en üstte “Hızlı filtreler” başlığı altında; geniş pencerede düğme açık filtreyi kendi yazar (“Yarım kalanlar, 24 bit”), yanındaki ✕ temizler. Telefonda (1.1.1) Seçenekler'in içinde; açık filtre “Filtre: Yarım kalanlar, 24 bit” satırıyla görünür |
| Seçenekler | Options | | | Telefonda Müzik'in üstündeki çiplerin ⋮'si (1.1.1, tasarımın): Filtrele (1.6.0: hızlı filtreler onun içinde), Klasör ekle |
| harf dalgası, Harfe atla | letter wave, Jump to a letter | | alphabet scroller | Müzik listesinin sonundaki harfler (1.1.1, tasarımın): her harfin çizgisi o harfin altındakiler kadar uzun, listenin başındaki harfinki mürekkep renginde; dokunup kaydırınca liste o harfe gider. Tablette (1.1.2) kapakların yanında harfler yazılı, görünenler açık bir bandın üstünde; satırların yanında yalnız çizgiler |
| ayrıntı paneli | inspector | | | Tablette ve DeX'te Müzik'in sağındaki panel (Desktop Kit 1.0). 1.1.2'den (tasarımın) başlığı görünümün adı, büyük harflerle: “Şimdi çalıyor” (plak, dalga biçimi, oynatıcı, Sıradaki; seçili başka bir parçanın etiketleri “Seçili parça”), “Sinyal yolu”, “Sözler”, “Sıra” ⋯'deki Seçenekler'den seçilir; orada Görselleştirici, Tam ekran görselleştirici, Yayınla… ve “Ayrıntı panelini gizle” (Ctrl+I) da var. Gizliyken başlıktaki düğme gösterir. Panel açıkken (1.1.5: ne gösterirse göstersin) alttaki oynatıcı çubuğu çekilir; tablette ve DeX'te oynatıcıyı açmak büyük oynatıcıyı değil, paneli çalanla açar. 1.6.0: “Sözler” ve “Sıra” ⋯'nin yanında kendi düğmelerinde; “Şimdi çalıyor” dışındaki görünümlerin altında çalanın şeridi durur, dokununca ona döner |
| Müzik, podcast ya da radyo ara | Search music, podcasts or radio | Müzikte ara; Albüm, sanatçı ya da parça | Search music; Album, artist or track | Arama sayfasının alanı ve tablette (1.1.2, tasarımın) Müzik'in ebru şeridinin üstünde ona götüren alan: 1.6.0'dan ikisi aynı cümleyi söyler. Fareyle menü çubuğunun alanı onun yerine. Podcastler'in ve Radyo'nun şeridinde yoktur (1.6.0): onların kendi arama kutusu vardır |
| Bir yıldır açmadıkların | Not opened for a year | | | Tablette kenar çubuğunda (1.1.2, tasarımın): en az bir yıl önce çalınmış, o günden beri çalınmamış albümlerden en çok çalınan üçü, yamuk kapaklarla; dokununca albüm çalar. Böyle albüm yoksa görünmez |
| en-boy oranı | aspect ratio | | | “2,39:1” / “2.39:1”; “Doldur” görüntüyü kırparak ekranı doldurur |
| ton eşleme | tone mapping | | | HDR görüntüyü SDR ekrana uyarlar |
| geçmeli tarama | deinterlacing | | | |
| bant giderme | debanding | | | |
| gecikme | delay | | | “Pozitif: ses daha geç gelir”; adımlar 10 ve 50 ms. Sözlerde 0,1 sn adımla (Alt+G, Alt+H), parça başına saklanır |
| kayıt, kayda almak | recording, record | | | Oynayanın akışı geldiği gibi yazılır (Shift+R, VLC'nin Playback › Record'u); “Kayda al”, “Kaydı durdur”, Ayarlar › Kayıt. “Kaydetmek” yalnızca dosyanın yazılması için: “Kaydediliyor… %45” |
| radyo kaydı, parça kesme | radio recording, track splitting | | | Radyonun akışı ayrı bir bağlantıyla alınır, ICY parça adı değişince kare sınırında kesilir (Alt+R, Alt+Shift+R sekmeyi açar); kesim örnek hassasiyetinde değildir (rehberde yazar) |
| eksik parça | partial track | | | Başı ya da sonu kesilmiş ya da en kısa süreden kısa parça; “Eksik” rozeti, “Yalnızca tam parçaları tut” |
| zamanlanmış kayıt | scheduled recording | | | Radyo, saat, süre ya da bitiş ve tekrar: bir kez, her gün, hafta içi, haftalık |
| çalışma (zamanlamanın) | run | | | Zamanlanmış kaydın bir günkü penceresi; sonucu “Son çalışma: kaydedildi / durduruldu / kesildi / kaçırıldı” diye zamanlama satırında yazar. Kesildi: cihaz ya da uygulama yeniden başlayınca yarıda kalan; kaçırıldı: zamanı kimse kayıt yapmadan geçen |
| HLS akışı | HLS stream | | | Parça parça (.m3u8 çalma listesiyle) gelen radyo akışı; kayıtta oturum başına tek dosya olur, şifreliyse kayda alınmaz |
| zamana atla | jump to time | | | Ctrl+T; “1:12:33”, “72:33”, “45 sn”, “+30”, “%50” yazılır |
| resim içinde resim | picture in picture | | | Küçük pencerede: 10 sn geri, oynat ya da duraklat, 10 sn ileri |
| ipucu | tooltip | | | |
| dokunun, tıklayın, basın | tap, click, press | | | Dokunmatikte “dokunun”, farede “tıklayın”, klavyede “basın” |
| akıllı liste | smart list | otomatik liste, dinamik liste | auto playlist | Kurallarla kendiliğinden dolan çalma listesi; “Kuralları düzenle…”, “Parçalar uysun: tüm kurallara / herhangi bir kurala” |
| kopyasını yapmak | duplicate | klonlamak, çoğaltmak | clone | Çalma listesinin ya da akıllı listenin aynı parçalarla ve aynı sırayla yeni bir kopyası: “Kopyasını yap”; adı “Akşam (kopya)”, geri alınır |
| kural | rule | ölçüt | criterion | Akıllı listenin bir satırı: alan, işleç, değer (“Puan en az 4”, “Eklenme en çok 30 gün önce”) |
| CUE sayfası | CUE sheet | cue dosyası | cue file | Tek dosyalık albümün parça listesi (album.cue): parçaları kütüphanede ayrı ayrı görünür, örnek doğruluğunda çalınır; her parça dosyasının adresi ve sayfadaki numarasıyla bilinir (“…/album.flac#cue=3”) |
| tracker modülü | tracker module | mod dosyası, tracker şarkısı | mod file | MOD, XM, S3M, IT, MPTM… libopenmpt'nin çaldığı modül biçimleri; motor çalarken sentezler, kütüphane türünü (XM, IT…) format olarak gösterir |
| puan | rating | derecelendirme, skor | score | 1–5 yıldız; “Puan ver…”, “Puanı kaldır”, “Puan verilmedi” |
| çalınma, atlama | play count, skip | | | Bir parça yarısı ya da dört dakikası dinlenince çalınmış, ondan önce başka parçaya geçilince atlanmış sayılır; “Son çalınma” |
| yarım kalanlar, hiç çalınmayanlar, bu yıl eklenenler | partly played, never played, added this year | hiç dinlenmeyenler, yarım dinlenenler | half-heard | Müzik'in hızlı filtreleri (1.1.0; 1.6.0: Filtrele'nin panelinde, en çok biri seçili): parçalarından bazıları çalınmış ama hepsi değil, hiçbiri çalınmamış, bir parçası bu yıl eklenmiş gruplar. Müzik için “çalınma” (yukarıda); “dinlendi” podcast bölümünündür |
| scrobble | scrobbling, scrobble | | | Çalınan müziğin Last.fm ve ListenBrainz'e gönderilen kaydı (Ayarlar › Scrobble): 30 sn'den uzun bir parçanın yarısı ya da dört dakikası dinlenince sayılır; video, podcast ve akış gönderilmez. Çevrimdışıyken cihazda bekler: “3 scrobble gönderilmeyi bekliyor”. Türkçede olduğu gibi yazılır, ek kesmeyle: “scrobble'lar” |
| belirteç | token | token, jeton | | ListenBrainz'in kullanıcıya verdiği anahtar: ayarlar sayfasından kopyalanıp yapıştırılır, cihazda şifrelenerek saklanır; “Belirteci denetle”. Last.fm'de saklanan ise “oturum anahtarı”dır, parola saklanmaz |
| uyku zamanlayıcısı | sleep timer | uyku modu, kapanma zamanlayıcısı | sleep mode | Süre bitince ya da çalan parça bitince oynatmayı durdurur (Alt+S); “Parça sonu”, “+15 dk”, “Zamanlayıcıyı kapat” |
| alarm | alarm | çalar saat | alarm clock | Ayarlar › Alarm; müzikle ya da internet radyosuyla çalar, ses düzeyi sessizlikten yükselir. Android'in “alarm saati” (alarm clock) olarak kurulur |
| yedek, yedeklemek | backup, back up | | | Ayarlar › Yedekleme: ayarlar, kısayollar, cihaz profilleri, çalma ve akıllı listeler, puanlar ve çalınmalar, sözler, dosya ayarları ve elle seçilen kapaklar tek bir ZIP dosyasında; hesap girişleri, ebeveyn denetiminin PIN'i ve bu cihazın klasör izinleri yazılmaz |
| geri yüklemek | restore | | | Bir yedekten seçilen bölümleri geri koymak: aynı adlı olanlar yedektekiyle değişir, puanlar ve çalınmalar birleştirilir, hiçbir şey silinmez |
| gecikme profili | latency profile | latans, gecikme ayarı | lag profile | Bir çıkış cihazının (Bluetooth kulaklık, AV alıcı, USB DAC) ne kadar geç çaldığı, ms olarak; cihaz çıkış olunca uygulanır. Ayarlar › Gecikme profilleri; “Şimdi: Galaxy Buds2 Pro · +180 ms”, “Kullanımda” |
| test sesi | test tone | cıvıltı, bip | chirp, beep | Gecikme ölçümünde çalınan beş kısa ses; mikrofonla duyulan, çalınanla karşılaştırılır. “Test sesleri duyulmadı” |
| yayılım | spread | sapma, dağılım | deviation | Ölçümün tekrarlarının birbirinden en çok ne kadar ayrıldığı (en büyük eksi en küçük): “yayılım 4 ms”; 20 ms'yi aşarsa ölçüm tutarsızdır |
| mikrofon yolu | microphone path | kalibrasyon | calibration | Dahili hoparlörün ölçülen gidiş dönüş süresi; öteki cihazların ölçümünden düşülen referans, gecikme olarak uygulanmaz |
| podcast, abonelik | podcast, subscription | | | “Podcastler” ekranı; Türkçede de “podcast”, çoğulu “podcastler”. “Abone ol” / “Subscribe”, eklenince “Abone” / “Subscribed”, “Abonelikten çık” / “Unsubscribe”. Bölümü “bölüm” (episode). Podcastler ekranının iki sekmesi (1.6.0): “Abonelikler” / “Subscriptions” ve “Keşfet” / “Discover”. Podcast'in sayfası abone olmadan da açılır, bölümleri oynatılır; ana düğmesi o zaman “Abone ol”, sonra “Son bölümü oynat” ya da “Devam et · 12:40” |
| yayın, RSS adresi | feed, RSS address | besleme | | Bir podcast'in RSS ya da Atom dosyası ve adresi: “RSS adresiyle ekle…”, “Bu adres bir podcast yayını değil” |
| yeni bölüm | new episode | | | Aboneliğin ardından listeye giren, dinlenmemiş bölüm: kapakta “3 yeni”; Podcastler ekranında aboneliklerin üstünde (1.6.0) “Yeni bölümler” / “New episodes”, gerisi “Tümü” ile. Satırında yazı değil, adının altında bir nokta durur |
| devam eden bölüm | continue listening | | | Android Auto'nun Podcastler sekmesinde yarıda bırakılmış, dinlenmemiş bölümler, en son dinlenen başta: “Devam eden bölümler”; Podcastler ekranında aboneliklerin üstünde (1.6.0): “Devam et” / “Continue listening”, kartlarında “23 dk kaldı” |
| kategori | category | | | Android Auto'nun Radyo sekmesinde radyo rehberinin en çok kullanılan etiketleri: “Kategoriler”; altında o etiketin radyoları, en çok dinlenen başta |
| en çok dinlenenler, en çok beğenilenler | most listened, most liked | | | Android Auto'nun Radyo sekmesinde radyo rehberinin bütün dünyadaki radyoları: dinlenme sayısına göre “En çok dinlenenler”, oylara göre “En çok beğenilenler”; “Ülkeler” (cihazın ülkesi başta, sonra adına göre) ve “Diller” de en çok dinlenen radyodan başlar. Uzun liste sayfa sayfa gelir, son satırı “Daha fazla radyo”. Çalınan radyolar “Son dinlenenler”de; her radyoda “Favorilere ekle” ya da “Favorilerden çıkar” |
| karıştırarak çalmak | shuffle | | | Parçaları rastgele sırayla çalmak: Müzik sayfasında “Karıştır”; Android Auto'nun Müzik sekmesinin ilk satırı “Tüm müziği karıştırarak çal”, son satırı A'dan Z'ye “Tüm parçalar” |
| keşfetmek | discover | | | Abone olunmamış podcastleri bulmak: “Keşfet”. Podcastler ekranında (1.6.0) “Popüler”, kategoriler ve ülke düğmesi; Android Auto'nun Podcastler sekmesinde altında “Popüler programlar” (cihazın ülkesinde en çok dinlenenler, Apple Podcasts'in listesinden), “Kategoriler”, “Ülkeler” |
| programlarım | my shows | | | Android Auto'nun Podcastler sekmesinde abone olunan programlar: “Programlarım”; aramada abone olunmamış olanlar “Yeni podcastler” başlığı altında |
| dinlendi, dinlenmedi | played, unplayed | | | Podcast bölümünün durumu: “Dinlendi olarak işaretle”; podcast sayfasının süzgeci (1.6.0): “Tümü · Dinlenmemiş · İndirilen” / “All · Unplayed · Downloaded”, yanında sıra “En yeni” / “En eski” |
| OPML | OPML | | | Podcast listesi dosyası; AntennaPod, Pocket Casts, Podcast Addict ve Overcast aynı biçimi okur ve yazar: “OPML içe aktar…”, “OPML dışa aktar…” |
| kısım (podcast'te) | chapter | | | Bir podcast bölümünün içindeki başlıklı aralıklar; bölüm (episode) ile karışmasın diye: “Kısımlar” sekmesi, “Sonraki kısım” |
| döküm | transcript | | | Bir podcast bölümünde söylenenlerin yazılı hali (SRT, VTT, JSON, HTML); zamanlıysa oynatmayı izler: “Döküm” sekmesi, “Dökümde ara” |
| indirmek, indirme | download | | | Podcast bölümünü cihaza almak: “İndir”, “İndirileni sil”; süren indirmeyi durdurmak “İptal” |
| depolama sınırı | storage limit | | | Ayarlar › Podcastler: indirmelerin kaplayabileceği yer, GB ile |
| ses yükseltme | volume boost | | | Podcast programının kısık kayıtlarını ses düzeyinizin üstüne çıkarmak (kapalı, hafif, güçlü); diğer medya etkilenmez: “Ses yükseltme” (program ayarlarında) |
| giriş, kapanış | intro, outro | | | Bir podcast bölümünün başında ve sonunda atlanan saniyeler: “Girişi atla”, “Kapanışı atla” |
| bağlantı kopması | dropout | | | Akışla çalan bir bölümün bağlantısı sonundan önce gidince (ağ kaybı, Wi-Fi'den mobil veriye geçiş) bölüm bitmiş sayılmaz, kaldığı yerden yeniden açılır; olmazsa “Bağlantı koptu, bölüm sürdürülemedi.” Radyoda ve canlı akışta aynı adrese yeniden bağlanılır; olmazsa “Yayın koptu, yeniden bağlanılamadı.” Açık kalıp veri getirmeyen bağlantı da kopmuş sayılır. Beklerken oynatıcı koptuğu andaki gibi çalıyor ya da duraklatılmış görünür; duraklatılmışken olmazsa öğe kalır: “Yayın koptu, yeniden bağlanılamadı. Oynatınca yeniden bağlanılır.” |
| dönüştürmek | convert | | transcode | Bir müzik dosyasını başka bir biçimde (Opus, MP3, AAC) yeni bir dosyaya yazmak; asıl dosyaya dokunulmaz: “Dönüştür…”, “Dönüştürme bitti” |
| hedef klasör | destination folder | | target folder | Dönüştürülen dosyaların yazıldığı, sistemin seçicisiyle bir kez seçilen klasör |
| kayıplı | lossy | | | MP3, AAC, Opus, Vorbis gibi biçimler; kayıplı bir parça yeniden dönüştürülünce kalitesi biraz daha düşer |
| stereoya indirmek | mix down | | | Çok kanallı sesi (5.1, 7.1) ITU-R BS.775'in matrisiyle iki kanala karıştırmak; LFE katılmaz, taşmayacak biçimde küçültülür: “Stereoya indir”. Dönüştürücüde MP3 her zaman stereodur |
| widget | widget | pencere öğesi, araç takımı | | Ana ekrandaki Nağmedar oynatıcısı (4×1, büyütülünce kapaklı 4×2); Türkçede de “widget”: “Nağmedar'ın widget'ı” |
| kısa haber | notice | | toast, snackbar | Pencerenin altında birkaç saniye görünen söz: “Kopyalandı”, “Sıraya eklendi”, “Oynatma hazırlanıyor…”. Android'in bildirim çekmecesindekine “bildirim” denir |
| süre sınırı | time limit | | | Android 15'in arka plandaki (ön plan hizmeti olarak süren) işlere koyduğu günlük sınır: veri eşitleme ve medya işleme için ayrı ayrı günde altı saat; “Android'in süre sınırı doldu” |
| Kurtarılan (klasör) | Recovered (folder) | | | Yarıda kalmış bir etiket yazımının, dosyaya geri konamayan (dosya o arada başka yerde değişmiş ya da bir hafta bulunamamış) önceki kopyasının konduğu klasör; uygulamanın depodaki klasöründe (Android/data/…/files). Kısa haber nerede olduğunu söyler |
| geliştirici araçları | developer tools | | | Ayarlar'ın sonunda kapalı duran satır (1.0.1): açılınca Laboratuvar ve Performans altında görünür; günlük kullanım için gerekmez |
| etiket düzenleyici | tag editor | | | 1.2.0 (Metamatik'in): bir ya da birkaç parçanın etiketlerini dosyaya yazan düzenleyici. Tablette ve DeX'te ayrıntı panelinin “Düzenle” görünümü, telefonda “Etiketleri düzenle” sayfası; parçanın menüsünde “Etiketleri düzenle…”. Dosyaya yalnızca değişen yazılır; her kayıttan önce yedek alınır ve kısa haberdeki “Geri al” geri yükler. Başka uygulamanın paylaştığı dosya da “Etiketleri düzenle” ile açılır |
| tüm etiketler | all tags | | | Etiket düzenleyicinin son bölümü: adı olan alanların dışındaki bütün etiketler adlarıyla (MUSICBRAINZ_TRACKID, REPLAYGAIN_TRACK_GAIN); “Etiket ekle” yenisini ekler |
| farklı değerler | different values | | | Birkaç parça birlikte düzenlenirken bir alanda parçaların değerleri ayrıysa alanın yerinde yazan; yazılan değer hepsine yazılır, boş bırakılan alan her parçada kendi değeriyle kalır |
| bozuk yazı | garbled text | | mojibake | Yanlış karakter setiyle okunmuş yazı (“MoÄŸollar”, “Moðollar”): düzenleyici düzeltilmiş halini önerir, “Düzelt” onu kaydedilecek değişiklik yapar |
| katalog | catalogue | | | 1.3.0: etiket düzenleyicinin bilgi, kapak ve albüm aradığı yerler: MusicBrainz, Deezer, iTunes (Ayarlar › Etiket düzenleyici › Kataloglar); gönderilen yalnızca aranandır |
| eşleşme | match | | | Bulunan sonucun parçaya ne kadar uyduğu: “çok iyi eşleşme”, “iyi eşleşme”, “zayıf eşleşme” |
| MusicBrainz kimlikleri | MusicBrainz identifiers | | | “Bilgi ara”nın MusicBrainz sonucuyla dosyaya yazılabilen kimlikler (parçanın, sanatçının, albümün). 1.6.0: tek satırda, kaç tane yazılacağıyla: “MusicBrainz kaydı: 3 kimlik”; dosyadakinden eksiltecek olan yazılmaz: “Dosyadaki farklı 1 kimlik olduğu gibi kalır” |
| toplu işlemler | batch tools | | | 1.3.0: birkaç parça birlikte düzenlenirken albümleri birleştirmek, sırayla numaralamak, dosya adından etiket almak, bozuk yazıları her parçada düzeltmek |
| silmek (parçayı) | delete (a track) | | | 1.3.0: Müzik'te “Sil…”: parçanın dosyası cihazdan silinir, sıradan ve kütüphaneden kalkar; önce sorulur, geri alınamaz. Çalma listesinden çıkarmak “Listeden kaldır”dır, dosyaya dokunmaz |
| sahte FLAC, gerçek kayıpsız | fake FLAC, real lossless | | | 1.4.0 (Metamatik'in): kayıplı bir dosyadan (MP3, AAC) yapılmış FLAC ya da WAV; gerçeği kadar büyüktür ama kayıplı olanın sesidir. Karar spektrumdan okunur: “Gerçek kayıpsız görünüyor”, “Kayıplı bir dosyadan yapılmış”, “Büyük olasılıkla kayıplı bir dosyadan yapılmış”; tabloda “Sahte FLAC”, “Gerçek kayıpsız”. Filtredeki “Sahte FLAC” WAV'ları da kapsar |
| büyütülmüş | upscaled | | | 1.4.0: kayıpsız ama taşıdığından yüksek çözünürlük söyleyen dosya: sesi düşük örnekleme hızında biten ya da bit derinliğinin bir kısmını kullanan |
| kütüphane denetimi, Denetim | library checks | | | 1.4.0: arka planda, her dosya bir kez: kayıpsız dosyaların sesi ve bütün dosyaların etiketleri (Ayarlar › Etiket düzenleyici › Kütüphane denetimi). Müzik › Filtre › Denetim'in listeleri: “Düzeltilecekler” (sanatçı, albüm, albüm sanatçısı, tarih ya da parça numarası eksik), “Sahte FLAC”, “Kapaksızlar”, “Bozuk yazılılar” |
| kalite (sütun) | quality (column) | | | 1.4.0: tablonun ve ayrıntı panelinin, FLAC ve WAV için denetimin kararını yazan sütunu: “Gerçek kayıpsız”, “Sahte FLAC”, “Denetlenmedi”; kayıplı biçimde çizgi |
| Walkman'e aktar | Copy to Walkman | | | 1.5.0 (Walkman Sync): Araçlar'daki sayfa; tabletin kartındaki yeni müzikler Walkman'in kartına yalnızca eklenerek kopyalanır. Görünümleri “Kartlar”, “Yeni müzikler”, “Aktarım” |
| kaynak kart, hedef kart | source card, target card | | | 1.5.0: müziğin okunduğu tabletin SD kartı (yalnızca okunur) ve kopyalandığı Walkman'in kartı |
| aktarım kaydı | transfer record | | | 1.5.0: Walkman kartının kökünde, ne aktarıldığını tutan dosya (`.walkman_sync_index.json`); yalnızca eklenir, yedeği tutulur |

## Özel adlar

Bu adlar olduğu gibi yazılır; yukarıdaki tablo onları denetlemez.

- AutoEq
- EBU R128
- GNU General Public License
- Last.fm
- ListenBrainz
- LRCLIB
- ReplayGain
- SIL Open Font License
- VLC for Android

## Yazım kuralları

1. Kullanıcıya “siz” diye seslenilir: “seçin”, “basın”, “değiştirebilirsiniz”. (test)
2. Büyük harf yalnızca cümle başında ve özel adlarda, iki dilde de: “Klasik arayüz”,
   “Open in new window”.
3. Kısayollar artıyla ve boşluksuz yazılır: Ctrl+K, Ctrl+Shift+N. (test)
4. Üç nokta tek karakterdir: “Dosya aç…”. (test)
5. Tırnak “…” biçimindedir; düz tırnak (") yalnızca arama sözdizimi örneğinde, çünkü aramada
   öyle yazılır. (test)
6. Sayı ile birim arasında boşluk vardır: “50 ms”, “44,1 kHz”, “10 sn”. (test)
7. Ondalık ayırıcı dile göredir: Türkçede virgül (23,976 Hz), İngilizcede nokta. Sayılar
   koddan dile göre biçimlenir (`NumberFormat`, `getString` yer tutucuları). Teknik gösterimler
   (5.1, 7.1, 24/96, 16/44.1, P8.1, sürüm numaraları) iki dilde de noktalıdır.
8. Yüzde Türkçede sayıdan önce (%50), İngilizcede sonra (50%) yazılır.
9. Eksi işareti “−” (U+2212): “−50 ms”; artı “+50 ms”; aralık “±50 ms”.
10. Ayraç, iki yanında boşlukla orta noktadır: “Klavye: Türkçe Q · tuşlar üzerlerinde yazdığı gibi”.
11. Menü yolu “›” ile yazılır: “Ayarlar › Ses”.
12. Süre kısaltmaları: Türkçede sn, dk, sa; İngilizcede s, min, h.
13. Çeviri metni kodda büyütülüp küçültülmez. Bir başlık büyük harfle gösterilecekse arayüzün
    diliyle büyütülür (`uppercase(currentLocale())`: “MÜZİK”, “MUSIC”); kodlar ve kısaltmalar
    `Locale.ROOT` ile (“QAI”, “HEVC”). (test)
14. Arama Türkçe harfleri eşler: “isik” “Işık”ı, “kamu mali” “Kamu malı”nı bulur
    (`foldForSearch`).
15. Kodda kullanıcıya görünen sabit metin yazılmaz; her metin iki dilde kaynak dosyalarındadır.
    (test)

## İstisnalar

- Laboratuvar (Ayarlar › Laboratuvar) raporlarının gövdesi: MVP0 deneylerinin (SP-01, SP-02)
  tanı çıktısıdır, kopyalanıp deneyin karar notuna yapıştırılır; Türkçe kalır. Araçların adları,
  açıklamaları ve seçenekleri iki dildedir.
- Lisans metinleri ve kütüphanelerin telif satırları özgün dillerinde (İngilizce) kalır;
  lisansların kısa adları Türkçeleşir (“Kamu malı”, “3 maddeli BSD”).
- Klasik arayüz (VLC'nin kendi ekranları) VLC'nin çevirileriyle gelir; bu sözlük yeni arayüz ve
  Nağmedar'ın eklediği metinler içindir.
