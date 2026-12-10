package com.example.data

import com.example.R
import com.example.model.CategoryItem
import com.example.model.CountryDialCode
import com.example.model.Product
import com.example.model.SubCategoryItem

object SampleCatalog {

    val countryCodes: List<CountryDialCode> = listOf(
        CountryDialCode("🇾🇪", "اليمن", "+967"),
        CountryDialCode("🇸🇦", "السعودية", "+966"),
        CountryDialCode("🇦🇪", "الإمارات", "+971"),
        CountryDialCode("🇪🇬", "مصر", "+20"),
        CountryDialCode("🇯🇴", "الأردن", "+962")
    )

    val categories: List<CategoryItem> = listOf(
        CategoryItem(
            id = "cat_electronics",
            name = "الإلكترونيات",
            imageRes = R.drawable.img_beauty_care,
            subCategories = listOf(
                SubCategoryItem("sub_energy_power", "Energy Power", R.drawable.img_beauty_care),
                SubCategoryItem("sub_kimi", "Kimi", R.drawable.img_luxury_watch),
                SubCategoryItem("sub_yoonate", "Yoonate", null),
                SubCategoryItem("sub_broan", "Broan", null),
                SubCategoryItem("sub_hoohan", "Hoohan", null)
            )
        ),
        CategoryItem(
            id = "cat_women_perfumes",
            name = "عطور نسائي",
            imageRes = R.drawable.img_perfume_amber,
            subCategories = listOf(
                SubCategoryItem("sub_selective_w", "Selective Collection", R.drawable.img_perfume_loverblue),
                SubCategoryItem("sub_musk_w", "Musk Luxury", R.drawable.img_perfume_amber),
                SubCategoryItem("sub_abrad_w", "Abrad", R.drawable.img_perfume_amber),
                SubCategoryItem("sub_floral", "نسمات الورد", null),
                SubCategoryItem("sub_royal_oud", "العود الملكي", null)
            )
        ),
        CategoryItem(
            id = "cat_unisex_perfumes",
            name = "عطور نسائي/رجالي",
            imageRes = R.drawable.img_perfume_loverblue,
            subCategories = listOf(
                SubCategoryItem("sub_lover_blue", "Lover Blue", R.drawable.img_perfume_loverblue),
                SubCategoryItem("sub_abrad_energy", "Abrad Energy", R.drawable.img_perfume_amber),
                SubCategoryItem("sub_selective_262", "Selective 262", R.drawable.img_perfume_amber),
                SubCategoryItem("sub_dar_alteeb", "دار الطيب", null),
                SubCategoryItem("sub_amber_nights", "ليالي العنبر", null)
            )
        ),
        CategoryItem(
            id = "cat_men_watches",
            name = "ساعات رجالي",
            imageRes = R.drawable.img_luxury_watch,
            subCategories = listOf(
                SubCategoryItem("sub_classic_leather", "جلد كلاسيك", R.drawable.img_luxury_watch),
                SubCategoryItem("sub_gold_bezel", "إصدار ذهبي", R.drawable.img_luxury_watch),
                SubCategoryItem("sub_chrono_sport", "كرونو سبورت", null),
                SubCategoryItem("sub_royal_steel", "ستيل ملكي", null),
                SubCategoryItem("sub_heritage", "ساعات التراث", null)
            )
        ),
        CategoryItem(
            id = "cat_women_watches",
            name = "ساعات نسائي",
            imageRes = R.drawable.img_luxury_watch,
            subCategories = listOf(
                SubCategoryItem("sub_rose_gold", "روز جولد", R.drawable.img_luxury_watch),
                SubCategoryItem("sub_minimal", "مينيمال أنيق", R.drawable.img_luxury_watch),
                SubCategoryItem("sub_pearl", "ميناء لؤلؤي", null),
                SubCategoryItem("sub_mesh", "سوار شبكي", null),
                SubCategoryItem("sub_diamond", "إطار مرصع", null)
            )
        ),
        CategoryItem(
            id = "cat_hair_care",
            name = "العناية بالشعر",
            imageRes = R.drawable.img_beauty_care,
            subCategories = listOf(
                SubCategoryItem("sub_palette", "Palette", R.drawable.img_beauty_care),
                SubCategoryItem("sub_proxy", "Proxy", R.drawable.img_beauty_care),
                SubCategoryItem("sub_ardan", "Ardan Midas", R.drawable.img_beauty_care),
                SubCategoryItem("sub_essence", "Essence", null),
                SubCategoryItem("sub_silk_care", "العناية بالحرير", null)
            )
        )
    )

    val products: List<Product> = listOf(
        Product(
            id = "p_loverblue_72",
            name = "Lover Blue 72 Eau de Parfum",
            nameAr = "عطر لوفربلو 72",
            images = listOf(R.drawable.img_perfume_loverblue, R.drawable.img_perfume_amber),
            priceSar = 85.0,
            discountPercent = 20,
            category = "عطور نسائي/رجالي",
            subCategory = "Lover Blue",
            store = "أمين الدبعي",
            description = "عطر شرقي فرنسي فاخر يمزج بين انتعاش البرغموت الأزرق ودفء العنبر والمسك الأبيض، بثبات يدوم طوال اليوم وحضور يأسر الحواس.",
            benefits = listOf(
                "✨ ثبات عالٍ يدوم حتى 24 ساعة بتركيز أو دي بارفان",
                "✨ مزيج متوازن من الأخشاب الدافئة والنوتات البحرية المنعشة",
                "✨ تصميم زجاجة فاخر مناسب للإهداء والمناسبات الخاصة",
                "✨ مناسب للاستخدام اليومي والمسائي للرجال والنساء"
            ),
            rating = 0.0,
            reviewCount = 0,
            isFeaturedBanner = true
        ),
        Product(
            id = "p_abrad_80",
            name = "Abrad 80 Luxury Fragrance",
            nameAr = "عطر أبراد 80",
            images = listOf(R.drawable.img_perfume_amber, R.drawable.img_perfume_loverblue),
            priceSar = 95.0,
            discountPercent = 20,
            category = "عطور نسائي/رجالي",
            subCategory = "Abrad Energy",
            store = "أمين الدبعي",
            description = "توليفة عطرية غنية بنفحات الزعفران والعود المعتّق مع لمسة فانيليا مخملية تمنحك فخامة استثنائية في كل خطوة.",
            benefits = listOf(
                "✨ نفحات افتتاحية من الزعفران والهيل الفاخر",
                "✨ قلب عطري دافئ من العنبر الذهبي وخشب الصندل",
                "✨ فوحان مميز يترك انطباعاً لا يُنسى",
                "✨ عبوة أنيقة محكمة الإغلاق بحجم 80 مل"
            ),
            rating = 0.0,
            reviewCount = 0,
            isFeaturedBanner = true
        ),
        Product(
            id = "p_musk_80",
            name = "Musk 80 Velvet Edition",
            nameAr = "عطر مسك 80",
            images = listOf(R.drawable.img_perfume_amber, R.drawable.img_perfume_loverblue),
            priceSar = 90.0,
            discountPercent = 20,
            category = "عطور نسائي",
            subCategory = "Musk Luxury",
            store = "أمين الدبعي",
            description = "عبق المسك الصافي الممزوج ببتلات الياسمين والورد الطائفي ليمنحك نعومة وأناقة تدوم من الصباح حتى المساء.",
            benefits = listOf(
                "✨ مسك نقي لطيف على البشرة والملابس",
                "✨ لمسة زهرية ناعمة من الياسمين والورد",
                "✨ مثالي كهدية راقية بفضل التغليف الفاخر",
                "✨ ثبات ممتاز في الأجواء الدافئة"
            ),
            rating = 0.0,
            reviewCount = 0,
            isFeaturedBanner = true
        ),
        Product(
            id = "p_palette_color",
            name = "Palette Intensive Hair Color Cream",
            nameAr = "صبغة شعر باليت كريم غني بالزيوت",
            images = listOf(R.drawable.img_beauty_care),
            priceSar = 28.0,
            discountPercent = 20,
            category = "العناية بالشعر",
            subCategory = "Palette",
            store = "متجر الجمال العربي",
            description = "صبغة شعر كريمية من باليت تمنحك لوناً غنياً ولمعاناً طبيعياً مع تغطية كاملة للشيب وحماية لألياف الشعر.",
            benefits = listOf(
                "✨ تغطية مثالية للشيب بنسبة 100%",
                "✨ تركيبة مغذية بزيت الأرجان والكيراتين",
                "✨ لون يدوم طويلاً دون بهتان",
                "✨ سهلة التطبيق في المنزل خلال دقائق"
            ),
            rating = 0.0
        ),
        Product(
            id = "p_proxy_argan",
            name = "Proxy Pure Argan Hair Serum",
            nameAr = "زيت الأرجان بروكسي المغربي للشعر",
            images = listOf(R.drawable.img_beauty_care),
            priceSar = 42.0,
            discountPercent = 15,
            category = "العناية بالشعر",
            subCategory = "Proxy",
            store = "أمين الدبعي",
            description = "سيروم زيت الأرجان النقي من بروكسي يعيد الحيوية والنعومة للشعر التالف والجاف ويحميه من حرارة التصفيف.",
            benefits = listOf(
                "✨ يقلل من الهيشان وتقصف الأطراف فوراً",
                "✨ يمنح لمعاناً حريرياً بدون ملمس دهني",
                "✨ غني بفيتامين E والأحماض الدهنية المغذية",
                "✨ مناسب لجميع أنواع الشعر"
            ),
            rating = 0.0
        ),
        Product(
            id = "p_essence_mascara",
            name = "Essence Lash Princess Mascara",
            nameAr = "ماسكارا إيسنس لتكثيف وإطالة الرموش",
            images = listOf(R.drawable.img_beauty_care),
            priceSar = 24.0,
            discountPercent = 0,
            category = "العناية بالشعر",
            subCategory = "Essence",
            store = "متجر الجمال العربي",
            description = "ماسكارا إيسنس الأصلية بفرشاة مخروطية تمنح الرموش طولاً وكثافة مذهلة دون تكتل طوال اليوم.",
            benefits = listOf(
                "✨ سواد فاحم وتحديد دقيق لكل رمش",
                "✨ ثبات طويل دون تلطخ أو تساقط",
                "✨ خالية من العطور والبارابين"
            ),
            rating = 0.0
        ),
        Product(
            id = "p_ardan_midas",
            name = "Ardan Midas Repair Hair Cream",
            nameAr = "كريم شعر أردان ميداس المعالج",
            images = listOf(R.drawable.img_beauty_care),
            priceSar = 38.0,
            discountPercent = 20,
            category = "العناية بالشعر",
            subCategory = "Ardan Midas",
            store = "أمين الدبعي",
            description = "كريم ترطيب عميق للشعر من أردان ميداس يغذّي البصيلات ويسهّل التسريح مع رائحة عطرية لطيفة.",
            benefits = listOf(
                "✨ ترطيب مضاعف للشعر الجاف والمجعد",
                "✨ يفك التشابك بلطف ويمنع التكسر",
                "✨ حجم اقتصادي يكفي لاستخدام طويل"
            ),
            rating = 0.0
        ),
        Product(
            id = "p_selective_111",
            name = "Selective Collection Perfume 111",
            nameAr = "عطر سيلكتف كولكشن 111",
            images = listOf(R.drawable.img_perfume_loverblue),
            priceSar = 65.0,
            discountPercent = 20,
            category = "عطور نسائي",
            subCategory = "Selective Collection",
            store = "دار العطور الراقية",
            description = "إصدار رقم 111 من سيلكتف كولكشن بنفحات الفانيليا الفرنسية والكمثرى المنعشة لإطلالة أنثوية جذابة.",
            benefits = listOf(
                "✨ تركيز عطري فاخر يدوم لساعات طويلة",
                "✨ رائحة ناعمة تناسب الصباح والمساء",
                "✨ عبوة أنيقة سهلة الحمل في الحقيبة"
            ),
            rating = 0.0
        ),
        Product(
            id = "p_selective_262",
            name = "Selective Collection Perfume 262",
            nameAr = "عطر سيلكتف كولكشن 262",
            images = listOf(R.drawable.img_perfume_amber),
            priceSar = 70.0,
            discountPercent = 0,
            category = "عطور نسائي/رجالي",
            subCategory = "Selective 262",
            store = "دار العطور الراقية",
            description = "عطر رقم 262 بتركيبة جلدية خشبية مع لمسة توابل دافئة تمنح حضوراً واثقاً وفريداً.",
            benefits = listOf(
                "✨ توليفة متوازنة تناسب الجنسين",
                "✨ ثبات قوي على الأقمشة",
                "✨ تصميم كلاسيكي فاخر"
            ),
            rating = 0.0
        ),
        Product(
            id = "p_abrad_energy",
            name = "Abrad Energy Intense EDP",
            nameAr = "عطر أبراد إنيرجي المركز",
            images = listOf(R.drawable.img_perfume_amber, R.drawable.img_perfume_loverblue),
            priceSar = 88.0,
            discountPercent = 25,
            category = "عطور نسائي/رجالي",
            subCategory = "Abrad Energy",
            store = "أمين الدبعي",
            description = "عطر حيوي جريء بنفحات الحمضيات المنعشة والأخشاب العطرية يمنحك طاقة وتألقاً طوال اليوم.",
            benefits = listOf(
                "✨ أعلى نسبة خصم متوفرة في قسم العطور",
                "✨ فوحان قوي ومناسب للعمل والمناسبات",
                "✨ تركيبة مركزة تدوم طويلاً"
            ),
            rating = 0.0
        ),
        Product(
            id = "p_energy_brush",
            name = "Energy Power Hot Air Styling Brush",
            nameAr = "فرشاة التصفيف الحرارية إنيرجي باور",
            images = listOf(R.drawable.img_beauty_care),
            priceSar = 145.0,
            discountPercent = 20,
            category = "الإلكترونيات",
            subCategory = "Energy Power",
            store = "أمين الدبعي",
            description = "فرشاة هواء ساخن متعددة الوظائف بتقنية الأيونات من إنيرجي باور لتجفيف وتنعيم الشعر في خطوة واحدة دون تلف.",
            benefits = listOf(
                "✨ 3 مستويات حرارة وسرعة تناسب كل أنواع الشعر",
                "✨ تقنية أيونية لتقليل الهيشان وزيادة اللمعان",
                "✨ سلك دوار 360 درجة لسهولة التحكم",
                "✨ ضمان جودة وأداء سريع خلال دقائق"
            ),
            rating = 0.0
        ),
        Product(
            id = "p_watch_classic_men",
            name = "Classic Gold & Leather Men Watch",
            nameAr = "ساعة رجالية كلاسيك بإطار ذهبي وسوار جلد",
            images = listOf(R.drawable.img_luxury_watch),
            priceSar = 180.0,
            discountPercent = 20,
            category = "ساعات رجالي",
            subCategory = "جلد كلاسيك",
            store = "ركن الساعات الفاخرة",
            description = "ساعة رجالية فاخرة بإطار ذهبي مصقول وميناء داكن أنيق مع سوار جلد طبيعي مريح للارتداء اليومي والرسمي.",
            benefits = listOf(
                "✨ ماكينة كوارتز دقيقة وعالية الاعتمادية",
                "✨ زجاج مقاوم للخدش ومقاومة للماء اليومي",
                "✨ تأتي في علبة فاخرة مثالية للإهداء"
            ),
            rating = 0.0
        ),
        Product(
            id = "p_watch_elegant_women",
            name = "Elegant Gold Minimalist Women Watch",
            nameAr = "ساعة نسائية فاخرة بتصميم ذهبي أنيق",
            images = listOf(R.drawable.img_luxury_watch),
            priceSar = 165.0,
            discountPercent = 15,
            category = "ساعات نسائي",
            subCategory = "مينيمال أنيق",
            store = "ركن الساعات الفاخرة",
            description = "ساعة نسائية رقيقة تجمع بين البساطة العصرية والفخامة الذهبية لتكمل إطلالتك في كل مناسبة.",
            benefits = listOf(
                "✨ وزن خفيف وتصميم مريح على المعصم",
                "✨ طلاء ذهبي ثابت لا يتغير لونه",
                "✨ تناسب الإطلالات الرسمية والكاجوال"
            ),
            rating = 0.0
        ),
        Product(
            id = "p_kimi_trimmer",
            name = "Kimi Professional Hair & Beard Trimmer",
            nameAr = "ماكينة حلاقة كيمي الاحترافية اللاسلكية",
            images = listOf(R.drawable.img_luxury_watch),
            priceSar = 110.0,
            discountPercent = 0,
            category = "الإلكترونيات",
            subCategory = "Kimi",
            store = "أمين الدبعي",
            description = "ماكينة تشذيب وحلاقة لاسلكية من كيمي بشفرات ستانلس ستيل حادة وبطارية تدوم طويلاً للشحن السريع.",
            benefits = listOf(
                "✨ تشغيل هادئ ومحرك قوي عالي الكفاءة",
                "✨ شحن USB سريع مع أمشاط تدريج متعددة",
                "✨ تصميم معدني متين مريح لليد"
            ),
            rating = 0.0
        )
    )
}
