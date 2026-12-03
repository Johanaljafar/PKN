package com.example.data

internal object FaseAQuestions {
    val questions: List<QuizQuestion> = listOf(
        // ==================== KELAS 1 (Pancasila: 15 soal) ====================
        // Level 1 (5)
        QuizQuestion(101, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_1, "Dasar Pancasila", "Dasar negara Republik Indonesia adalah …", "Pancasila", listOf("Trisila", "Ekasila", "Piagam Madinah")),
        QuizQuestion(102, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_1, "Lambang Negara", "Lambang negara Republik Indonesia adalah …", "Garuda Pancasila", listOf("Harimau Sumatra", "Komodo Nusantara", "Elang Jawa")),
        QuizQuestion(103, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_1, "Lambang Sila", "Lambang sila pertama Pancasila pada perisai Garuda adalah …", "Bintang bersudut lima", listOf("Rantai emas", "Pohon beringin", "Padi dan kapas")),
        QuizQuestion(104, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_1, "Lambang Sila", "Lambang sila kedua Pancasila adalah …", "Rantai emas", listOf("Bintang", "Kepala banteng", "Pohon beringin")),
        QuizQuestion(105, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_1, "Pengamalan Sila", "Berdoa sebelum belajar di kelas merupakan cerminan nilai Pancasila sila ke-…", "1", listOf("3", "4", "5")),
        // Level 2 (5)
        QuizQuestion(106, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_2, "Bunyi Sila", "Sila pertama Pancasila berbunyi …", "Ketuhanan Yang Maha Esa", listOf("Kemanusiaan yang adil dan beradab", "Persatuan Indonesia", "Keadilan sosial bagi seluruh rakyat Indonesia")),
        QuizQuestion(107, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_2, "Bunyi Sila", "Sila kedua Pancasila berbunyi …", "Kemanusiaan yang adil dan beradab", listOf("Ketuhanan Yang Maha Esa", "Persatuan Indonesia", "Kerakyatan yang dipimpin oleh hikmat kebijaksanaan")),
        QuizQuestion(108, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_2, "Lambang Sila", "Lambang sila ketiga Pancasila adalah …", "Pohon beringin", listOf("Bintang", "Rantai", "Padi dan kapas")),
        QuizQuestion(109, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_2, "Pengamalan Sila", "Menyayangi adik dan membantu orang tua di rumah sesuai sila ke-…", "2", listOf("1", "4", "5")),
        QuizQuestion(110, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_2, "Pengamalan Sila", "Bermain rukun dengan semua teman di sekolah tanpa bertengkar mencerminkan sila ke-…", "3", listOf("1", "2", "4")),
        // Level 3 (5)
        QuizQuestion(111, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_3, "Lambang Sila", "Lambang sila keempat Pancasila adalah …", "Kepala banteng", listOf("Pohon beringin", "Bintang", "Rantai emas")),
        QuizQuestion(112, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_3, "Lambang Sila", "Lambang sila kelima Pancasila adalah …", "Padi dan kapas", listOf("Kepala banteng", "Rantai emas", "Bintang")),
        QuizQuestion(113, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_3, "Bendera & Lagu", "Bendera negara Indonesia disebut Sang Saka Merah Putih; warna merah melambangkan …", "Keberanian", listOf("Kesucian", "Kemakmuran", "Kedamaian")),
        QuizQuestion(114, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_3, "Bendera & Lagu", "Warna putih pada bendera Merah Putih melambangkan …", "Kesucian dan niat tulus", listOf("Keberanian", "Kekayaan alam", "Kekuasaan")),
        QuizQuestion(115, SchoolGrade.KELAS_1, QuizSubject.PANCASILA, QuestionLevel.LEVEL_3, "Pengamalan Sila", "Membagi kue kepada teman secara adil dan tidak curang merupakan contoh sila ke-…", "5", listOf("1", "2", "3")),

        // ==================== KELAS 1 (UUD & NKRI: 15 soal) ====================
        // Level 1 (5)
        QuizQuestion(116, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_1, "Aturan Rumah", "Contoh aturan di rumah sebelum berangkat ke sekolah adalah …", "Berpamitan kepada orang tua", listOf("Membuang sampah di kamar", "Membiarkan sepatu berserakan", "Tidur larut malam")),
        QuizQuestion(117, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_1, "Aturan Sekolah", "Saat guru sedang menjelaskan pelajaran di depan kelas, sikap yang baik adalah …", "Mendengarkan dengan tertib", listOf("Berlari keliling kelas", "Berteriak keras", "Memainkan bola di meja")),
        QuizQuestion(118, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_1, "Identitas NKRI", "Lagu kebangsaan negara Indonesia adalah …", "Indonesia Raya", listOf("Bagimu Negeri", "Garuda Pancasila", "Halo-Halo Bandung")),
        QuizQuestion(119, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_1, "Aturan Kelas", "Jika meminjam pensil milik teman sekelas, sikap kita sebaiknya …", "Meminta izin dan mengembalikannya", listOf("Menyembunyikannya di tas", "Mematahkannya", "Membawanya pulang tanpa bilang")),
        QuizQuestion(120, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_1, "Kebersihan", "Membuang bungkus jajanan di lingkungan sekolah harus ke …", "Tempat sampah", listOf("Laci meja teman", "Selokan kelas", "Halaman upacara")),
        // Level 2 (5)
        QuizQuestion(121, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_2, "Aturan Sekolah", "Mengucapkan terima kasih dan salam saat bertemu guru di sekolah adalah contoh menaati norma …", "Kesopanan", listOf("Pidana", "Perdata", "Tata negara")),
        QuizQuestion(122, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_2, "Tata Tertib", "Mengikuti jadwal piket menyapu kelas bersama kelompok merupakan contoh …", "Tanggung jawab terhadap aturan kelas", listOf("Pelanggaran tata tertib", "Sikap bermalas-malasan", "Memilih teman bermain")),
        QuizQuestion(123, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_2, "Kerukunan", "Jika ada teman yang berbeda asal daerah atau bahasa di kelas, kita harus …", "Menghormati dan berteman baik", listOf("Mengejek logatnya", "Menjauhinya", "Memaksanya pindah kelas")),
        QuizQuestion(124, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_2, "Identitas NKRI", "Ibu kota negara Indonesia sejak awal kemerdekaan adalah …", "Jakarta", listOf("Surabaya", "Bandung", "Medan")),
        QuizQuestion(125, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_2, "Aturan Bermain", "Saat bermain antre perosotan di taman sekolah, semua anak harus …", "Menunggu giliran dengan sabar", listOf("Saling mendorong dari belakang", "Menyerobot barisan depan", "Menutup akses teman lain")),
        // Level 3 (5)
        QuizQuestion(126, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_3, "Identitas NKRI", "NKRI merupakan singkatan dari …", "Negara Kesatuan Republik Indonesia", listOf("Negara Kerajaan Rakyat Indonesia", "Nusantara Kesatuan Republik Indo", "Negara Kepulauan Raya Indonesia")),
        QuizQuestion(127, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_3, "Hak Anak", "Contoh hak seorang siswa di lingkungan sekolah adalah …", "Mendapat pengajaran dan bimbingan dari guru", listOf("Membayar pajak kendaraan", "Membuat undang-undang", "Melantik pejabat negara")),
        QuizQuestion(128, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_3, "Kewajiban Siswa", "Contoh kewajiban seorang siswa di sekolah adalah …", "Mematuhi tata tertib sekolah dan menghormati guru", listOf("Mengabaikan jadwal piket", "Merusak fasilitas kelas", "Menolak tugas belajar")),
        QuizQuestion(129, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_3, "Sejarah Bangsa", "Lagu kebangsaan Indonesia Raya diciptakan oleh …", "Wage Rudolf Supratman", listOf("Ismail Marzuki", "Ibu Sud", "Cornel Simanjuntak")),
        QuizQuestion(130, SchoolGrade.KELAS_1, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_3, "Kemerdekaan", "Hari Kemerdekaan Republik Indonesia diperingati setiap tanggal …", "17 Agustus", listOf("1 Juni", "28 Oktober", "10 November")),

        // ==================== KELAS 2 (Pancasila: 15 soal) ====================
        // Level 1 (5)
        QuizQuestion(201, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_1, "Dasar Pancasila", "Kata Pancasila berasal dari bahasa Sanskerta, di mana 'panca' berarti …", "Lima", listOf("Empat", "Tiga", "Tujuh")),
        QuizQuestion(202, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_1, "Dasar Pancasila", "Dalam bahasa Sanskerta, kata 'sila' dalam Pancasila berarti …", "Dasar atau prinsip", listOf("Bendera", "Kerajaan", "Hukuman")),
        QuizQuestion(203, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_1, "Bunyi Sila", "Sila ketiga Pancasila berbunyi …", "Persatuan Indonesia", listOf("Ketuhanan Yang Maha Esa", "Keadilan sosial bagi seluruh rakyat Indonesia", "Kemanusiaan yang adil dan beradab")),
        QuizQuestion(204, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_1, "Bunyi Sila", "Sila kelima Pancasila berbunyi …", "Keadilan sosial bagi seluruh rakyat Indonesia", listOf("Persatuan Indonesia", "Ketuhanan Yang Maha Esa", "Kemanusiaan yang adil dan beradab")),
        QuizQuestion(205, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_1, "Pengamalan Sila", "Menjalankan ibadah sesuai agama dan kepercayaan masing-masing merupakan pengamalan sila ke-…", "1", listOf("2", "3", "5")),
        // Level 2 (5)
        QuizQuestion(206, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_2, "Bunyi Sila", "Sila keempat Pancasila diawali dengan kalimat …", "Kerakyatan yang dipimpin oleh hikmat kebijaksanaan…", listOf("Keadilan sosial bagi seluruh rakyat Indonesia", "Persatuan Indonesia", "Kemanusiaan yang adil dan beradab")),
        QuizQuestion(207, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_2, "Pengamalan Sila", "Saling menghormati teman yang berbeda agama saat beribadah merupakan wujud sikap …", "Toleransi beragama", listOf("Egoisme", "Diskriminasi", "Fanatisme sempit")),
        QuizQuestion(208, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_2, "Pengamalan Sila", "Menjenguk teman yang sedang sakit sebagai bentuk kepedulian sesama sesuai sila ke-…", "2", listOf("1", "4", "5")),
        QuizQuestion(209, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_2, "Pengamalan Sila", "Mengikuti upacara bendera dengan tertib dan cinta tanah air mencerminkan sila ke-…", "3", listOf("1", "2", "4")),
        QuizQuestion(210, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_2, "Pengamalan Sila", "Menyelesaikan masalah kelas dengan cara diskusi dan mufakat mencerminkan sila ke-…", "4", listOf("1", "2", "3")),
        // Level 3 (5)
        QuizQuestion(211, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_3, "Semboyan Negara", "Semboyan yang tertulis pada pita yang dicengkeram Burung Garuda adalah …", "Bhinneka Tunggal Ika", listOf("Tut Wuri Handayani", "Bersatu Kita Teguh", "Merdeka atau Mati")),
        QuizQuestion(212, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_3, "Semboyan Negara", "Arti dari semboyan 'Bhinneka Tunggal Ika' adalah …", "Berbeda-beda tetapi tetap satu jua", listOf("Satu bahasa satu bangsa saja", "Maju terus pantang mundur", "Bersatu dalam seragam yang sama")),
        QuizQuestion(213, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_3, "Pengamalan Sila", "Apabila hasil musyawarah sudah disepakati bersama, sikap kita sebaiknya …", "Melaksanakannya dengan tanggung jawab", listOf("Menolak jika tidak sesuai keinginan sendiri", "Meninggalkan rapat sebelum selesai", "Memprotes secara sepihak")),
        QuizQuestion(214, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_3, "Pengamalan Sila", "Menghindari sikap boros dan gemar menabung sesuai dengan pengamalan sila ke-…", "5", listOf("1", "2", "3")),
        QuizQuestion(215, SchoolGrade.KELAS_2, QuizSubject.PANCASILA, QuestionLevel.LEVEL_3, "Lambang Negara", "Jumlah keseluruhan sila Pancasila yang tergambar di perisai dada Garuda adalah …", "5 sila", listOf("3 sila", "4 sila", "7 sila")),

        // ==================== KELAS 2 (UUD & NKRI: 15 soal) ====================
        // Level 1 (5)
        QuizQuestion(216, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_1, "Aturan Masyarakat", "Tradisi bekerja sama membersihkan lingkungan kampung bersama warga disebut …", "Gotong royong", listOf("Individualisme", "Monopoli", "Kompetisi bebas")),
        QuizQuestion(217, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_1, "Wilayah NKRI", "Wilayah Indonesia membentang dari ujung barat hingga ujung timur, yaitu dari …", "Sabang sampai Merauke", listOf("Medan sampai Surabaya", "Aceh sampai Bali", "Jakarta sampai Makassar")),
        QuizQuestion(218, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_1, "Norma & Aturan", "Merasa bersalah dan menyesal ketika berbohong kepada orang tua menunjukkan bekerjanya norma …", "Kesusilaan", listOf("Hukum administrasi", "Pajak", "Lalu lintas")),
        QuizQuestion(219, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_1, "Norma & Aturan", "Memakai helm standar SNI saat berboncengan sepeda motor merupakan kepatuhan terhadap norma …", "Hukum", listOf("Kesusilaan", "Adat", "Sastra")),
        QuizQuestion(220, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_1, "Lingkungan", "Kewajiban menjaga kebersihan lingkungan sekitar tempat tinggal berada di pundak …", "Seluruh warga masyarakat", listOf("Petugas kebersihan saja", "Ketua RT saja", "Anak-anak saja")),
        // Level 2 (5)
        QuizQuestion(221, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_2, "Hak & Kewajiban", "Segala sesuatu yang harus kita laksanakan dengan penuh tanggung jawab disebut …", "Kewajiban", listOf("Hak", "Hadiah", "Keinginan")),
        QuizQuestion(222, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_2, "Hak & Kewajiban", "Segala sesuatu yang layak diterima setiap orang sesuai aturan disebut …", "Hak", listOf("Kewajiban", "Sanksi", "Denda")),
        QuizQuestion(223, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_2, "Norma", "Aturan hidup yang bersumber dari suara hati nurani manusia disebut norma …", "Kesusilaan", listOf("Hukum", "Kesopanan", "Adat dagang")),
        QuizQuestion(224, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_2, "Norma", "Aturan pergaulan yang berasal dari kebiasaan masyarakat seperti cara bertamu disebut norma …", "Kesopanan", listOf("Hukum", "Agama", "Lalu lintas")),
        QuizQuestion(225, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_2, "Identitas Nasional", "Bahasa persatuan bangsa Indonesia yang digunakan antarsuku di sekolah adalah …", "Bahasa Indonesia", listOf("Bahasa Jawa", "Bahasa Melayu Kuno", "Bahasa Sanskerta")),
        // Level 3 (5)
        QuizQuestion(226, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_3, "Sejarah Bangsa", "Proklamasi Kemerdekaan Indonesia tanggal 17 Agustus 1945 dibacakan oleh …", "Soekarno – Hatta", listOf("Yamin – Soepomo", "Sjahrir – Agus Salim", "Radjiman – Hamid II")),
        QuizQuestion(227, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_3, "Sejarah Bangsa", "Ibu Fatmawati berjasa besar pada Proklamasi 17 Agustus 1945 karena beliau …", "Menjahit bendera pusaka Sang Saka Merah Putih", listOf("Mengetik naskah proklamasi", "Mengubah lirik Indonesia Raya", "Memimpin rapat PPKI")),
        QuizQuestion(228, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_3, "Demokrasi Dasar", "Pemilihan ketua kelas secara musyawarah atau suara terbanyak melatih sikap …", "Berani berpendapat dan menerima hasil bersama", listOf("Memaksakan kehendak", "Curang saat penghitungan suara", "Acuh tak acuh")),
        QuizQuestion(229, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_3, "Konstitusi Dasar", "Hukum dasar tertulis tertinggi negara Indonesia adalah …", "UUD NRI Tahun 1945", listOf("Peraturan Daerah", "Keputusan Menteri", "Tata Tertib Sekolah")),
        QuizQuestion(230, SchoolGrade.KELAS_2, QuizSubject.UUD_NKRI, QuestionLevel.LEVEL_3, "Keselamatan Jalan", "Penyeberangan jalan bergaris putih yang aman bagi pejalan kaki di depan sekolah disebut …", "Zebra cross", listOf("Trotoar parkir", "Bahu jalan tol", "Jalur cepat")),
    )
}
