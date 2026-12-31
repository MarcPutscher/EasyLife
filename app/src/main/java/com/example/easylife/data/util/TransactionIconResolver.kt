package com.example.easylife.data.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Domäne einer erkannten Marke/eines Händlers, damit allgemeine Supermärkte (z. B. Kaufland)
 * bei einem allgemeinen Zweck wie „Einkauf“ das Marken-Icon zeigen, bei einem spezifischen
 * Zweck wie „Tiere“ jedoch das spezifische Themen-Icon (Katze) erhalten bleibt.
 */
enum class TransactionBrandDomain {
    GENERAL_RETAIL,
    FUEL,
    PET,
    POST,
    HEALTH,
    FOOD,
    FINANCE,
    DIY,
    FURNITURE,
    ELECTRONICS,
    FASHION,
    BOOKS_MEDIA,
    SPORT,
    ENERGY,
    INSURANCE,
    STREAMING,
    TELECOM,
    TRAVEL_MOBILITY,
    COSMETICS,
    AUTHORITY
}

/**
 * Alle 100 % offline verfügbaren Standard-Icon-Typen für Buchungen (71 deutsche Marken-Badges & Themen-Icons).
 */
enum class TransactionIconType(val key: String, val brandDomain: TransactionBrandDomain? = null) {
    // 1. Lebensmitteleinzelhandel & Discounter (12)
    BRAND_KAUFLAND("brand_kaufland", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_REWE("brand_rewe", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_LIDL("brand_lidl", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_ALDI("brand_aldi", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_EDEKA("brand_edeka", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_NETTO("brand_netto", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_PENNY("brand_penny", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_NORMA("brand_norma", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_GLOBUS("brand_globus", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_ALNATURA("brand_alnatura", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_MARKTKAUF("brand_marktkauf", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_TEGUT("brand_tegut", TransactionBrandDomain.GENERAL_RETAIL),

    // 2. Drogerien, Parfümerie & Optik (6)
    BRAND_DM("brand_dm", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_ROSSMANN("brand_rossmann", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_MUELLER("brand_mueller", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_BUDNI("brand_budni", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_DOUGLAS("brand_douglas", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_FIELMANN("brand_fielmann", TransactionBrandDomain.HEALTH),

    // 3. Elektronik & Technik (4)
    BRAND_MEDIAMARKT("brand_mediamarkt", TransactionBrandDomain.ELECTRONICS),
    BRAND_SATURN("brand_saturn", TransactionBrandDomain.ELECTRONICS),
    BRAND_EXPERT("brand_expert", TransactionBrandDomain.ELECTRONICS),
    BRAND_EURONICS("brand_euronics", TransactionBrandDomain.ELECTRONICS),

    // 4. Mode, Schuhe, Schmuck & Sport (17)
    BRAND_HM("brand_hm", TransactionBrandDomain.FASHION),
    BRAND_CA("brand_ca", TransactionBrandDomain.FASHION),
    BRAND_PEEK_CLOPPENBURG("brand_peek_cloppenburg", TransactionBrandDomain.FASHION),
    BRAND_ZALANDO("brand_zalando", TransactionBrandDomain.FASHION),
    BRAND_ABOUT_YOU("brand_about_you", TransactionBrandDomain.FASHION),
    BRAND_DEICHMANN("brand_deichmann", TransactionBrandDomain.FASHION),
    BRAND_ZARA("brand_zara", TransactionBrandDomain.FASHION),
    BRAND_MANGO("brand_mango", TransactionBrandDomain.FASHION),
    BRAND_NEW_YORKER("brand_new_yorker", TransactionBrandDomain.FASHION),
    BRAND_TAKKO("brand_takko", TransactionBrandDomain.FASHION),
    BRAND_ERNSTINGS("brand_ernstings", TransactionBrandDomain.FASHION),
    BRAND_KIK("brand_kik", TransactionBrandDomain.FASHION),
    BRAND_FOOT_LOCKER("brand_foot_locker", TransactionBrandDomain.FASHION),
    BRAND_JD_SPORTS("brand_jd_sports", TransactionBrandDomain.SPORT),
    BRAND_ADIDAS("brand_adidas", TransactionBrandDomain.SPORT),
    BRAND_DECATHLON("brand_decathlon", TransactionBrandDomain.SPORT),
    BRAND_CHRIST("brand_christ", TransactionBrandDomain.FASHION),

    // 5. Möbel, Baumarkt & Non-Food-Discounter (14)
    BRAND_IKEA("brand_ikea", TransactionBrandDomain.FURNITURE),
    BRAND_HOEFFNER("brand_hoeffner", TransactionBrandDomain.FURNITURE),
    BRAND_XXXLUTZ("brand_xxxlutz", TransactionBrandDomain.FURNITURE),
    BRAND_POCO("brand_poco", TransactionBrandDomain.FURNITURE),
    BRAND_ROLLER("brand_roller", TransactionBrandDomain.FURNITURE),
    BRAND_BAUHAUS("brand_bauhaus", TransactionBrandDomain.DIY),
    BRAND_OBI("brand_obi", TransactionBrandDomain.DIY),
    BRAND_HORNBACH("brand_hornbach", TransactionBrandDomain.DIY),
    BRAND_TOOM("brand_toom", TransactionBrandDomain.DIY),
    BRAND_HAGEBAU("brand_hagebau", TransactionBrandDomain.DIY),
    BRAND_ACTION("brand_action", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_TEDI("brand_tedi", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_NANU_NANA("brand_nanu_nana", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_WOOLWORTH("brand_woolworth", TransactionBrandDomain.GENERAL_RETAIL),

    // 6. Online, Versandhandel, Buch, Warenhaus & Tierbedarf (8)
    BRAND_AMAZON("brand_amazon", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_OTTO("brand_otto", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_EBAY("brand_ebay", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_TCHIBO("brand_tchibo", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_THALIA("brand_thalia", TransactionBrandDomain.BOOKS_MEDIA),
    BRAND_HUGENDUBEL("brand_hugendubel", TransactionBrandDomain.BOOKS_MEDIA),
    BRAND_GALERIA("brand_galeria", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_FRESSNAPF("brand_fressnapf", TransactionBrandDomain.PET),

    // 7. Post, Tanken, Gastronomie, Gesundheit & Finanzen (12)
    BRAND_DEUTSCHE_POST("brand_deutsche_post", TransactionBrandDomain.POST),
    BRAND_DHL("brand_dhl", TransactionBrandDomain.POST),
    BRAND_HERMES("brand_hermes", TransactionBrandDomain.POST),
    BRAND_ARAL("brand_aral", TransactionBrandDomain.FUEL),
    BRAND_SHELL("brand_shell", TransactionBrandDomain.FUEL),
    BRAND_MCDONALDS("brand_mcdonalds", TransactionBrandDomain.FOOD),
    BRAND_BURGER_KING("brand_burger_king", TransactionBrandDomain.FOOD),
    BRAND_LIEFERANDO("brand_lieferando", TransactionBrandDomain.FOOD),
    BRAND_APOTHEKE("brand_apotheke", TransactionBrandDomain.HEALTH),
    BRAND_PAYPAL("brand_paypal", TransactionBrandDomain.FINANCE),
    BRAND_SPARKASSE("brand_sparkasse", TransactionBrandDomain.FINANCE),
    BRAND_VOLKSBANK("brand_volksbank", TransactionBrandDomain.FINANCE),

    // 8. Erweiterte Alltagsmarken & Unternehmen (166)
    BRAND_PRIME_VIDEO("brand_prime_video", TransactionBrandDomain.STREAMING),
    BRAND_AMAZON_LOGISTICS("brand_amazon_logistics", TransactionBrandDomain.POST),
    BRAND_APPLE_PAY("brand_apple_pay", TransactionBrandDomain.FINANCE),
    BRAND_APPLE_MUSIC("brand_apple_music", TransactionBrandDomain.STREAMING),
    BRAND_APPLE_TV("brand_apple_tv", TransactionBrandDomain.STREAMING),
    BRAND_GOOGLE_PAY("brand_google_pay", TransactionBrandDomain.FINANCE),
    BRAND_UBER_EATS("brand_uber_eats", TransactionBrandDomain.FOOD),
    BRAND_KLEINANZEIGEN("brand_kleinanzeigen", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_POSTBANK("brand_postbank", TransactionBrandDomain.FINANCE),
    BRAND_EON("brand_eon", TransactionBrandDomain.ENERGY),
    BRAND_ENBW("brand_enbw", TransactionBrandDomain.ENERGY),
    BRAND_JYSK("brand_jysk", TransactionBrandDomain.FURNITURE),
    BRAND_LICHTBLICK("brand_lichtblick", TransactionBrandDomain.ENERGY),
    BRAND_RWE("brand_rwe", TransactionBrandDomain.ENERGY),
    BRAND_SACHSENENERGIE("brand_sachsenenergie", TransactionBrandDomain.ENERGY),
    BRAND_VATTENFALL("brand_vattenfall", TransactionBrandDomain.ENERGY),
    BRAND_AMERICAN_EXPRESS("brand_american_express", TransactionBrandDomain.FINANCE),
    BRAND_COMDIRECT("brand_comdirect", TransactionBrandDomain.FINANCE),
    BRAND_COMMERZBANK("brand_commerzbank", TransactionBrandDomain.FINANCE),
    BRAND_CONSORSBANK("brand_consorsbank", TransactionBrandDomain.FINANCE),
    BRAND_DEUTSCHE_BANK("brand_deutsche_bank", TransactionBrandDomain.FINANCE),
    BRAND_DKB("brand_dkb", TransactionBrandDomain.FINANCE),
    BRAND_ING("brand_ing", TransactionBrandDomain.FINANCE),
    BRAND_KLARNA("brand_klarna", TransactionBrandDomain.FINANCE),
    BRAND_MASTERCARD("brand_mastercard", TransactionBrandDomain.FINANCE),
    BRAND_N26("brand_n26", TransactionBrandDomain.FINANCE),
    BRAND_REVOLUT("brand_revolut", TransactionBrandDomain.FINANCE),
    BRAND_SCALABLE_CAPITAL("brand_scalable_capital", TransactionBrandDomain.FINANCE),
    BRAND_TRADE_REPUBLIC("brand_trade_republic", TransactionBrandDomain.FINANCE),
    BRAND_VISA("brand_visa", TransactionBrandDomain.FINANCE),
    BRAND_COLGATE("brand_colgate", TransactionBrandDomain.COSMETICS),
    BRAND_LOREAL("brand_loreal", TransactionBrandDomain.COSMETICS),
    BRAND_NIVEA("brand_nivea", TransactionBrandDomain.COSMETICS),
    BRAND_ORAL_B("brand_oral_b", TransactionBrandDomain.COSMETICS),
    BRAND_PAMPERS("brand_pampers", TransactionBrandDomain.COSMETICS),
    BRAND_PERSIL("brand_persil", TransactionBrandDomain.COSMETICS),
    BRAND_RITUALS("brand_rituals", TransactionBrandDomain.COSMETICS),
    BRAND_SCHWARZKOPF("brand_schwarzkopf", TransactionBrandDomain.COSMETICS),
    BRAND_COCA_COLA("brand_coca_cola", TransactionBrandDomain.FOOD),
    BRAND_DOMINOS("brand_dominos", TransactionBrandDomain.FOOD),
    BRAND_DR_OETKER("brand_dr_oetker", TransactionBrandDomain.FOOD),
    BRAND_FERRERO("brand_ferrero", TransactionBrandDomain.FOOD),
    BRAND_HARIBO("brand_haribo", TransactionBrandDomain.FOOD),
    BRAND_HELLOFRESH("brand_hellofresh", TransactionBrandDomain.FOOD),
    BRAND_KFC("brand_kfc", TransactionBrandDomain.FOOD),
    BRAND_MELITTA("brand_melitta", TransactionBrandDomain.FOOD),
    BRAND_MILKA("brand_milka", TransactionBrandDomain.FOOD),
    BRAND_NESTLE("brand_nestle", TransactionBrandDomain.FOOD),
    BRAND_NORDSEE("brand_nordsee", TransactionBrandDomain.FOOD),
    BRAND_PEPSICO("brand_pepsico", TransactionBrandDomain.FOOD),
    BRAND_RED_BULL("brand_red_bull", TransactionBrandDomain.FOOD),
    BRAND_RITTER_SPORT("brand_ritter_sport", TransactionBrandDomain.FOOD),
    BRAND_STARBUCKS("brand_starbucks", TransactionBrandDomain.FOOD),
    BRAND_SUBWAY("brand_subway", TransactionBrandDomain.FOOD),
    BRAND_WOLT("brand_wolt", TransactionBrandDomain.FOOD),
    BRAND_ADAC("brand_adac", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_AIRBNB("brand_airbnb", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_AUDI("brand_audi", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_BMW("brand_bmw", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_BOLT("brand_bolt", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_BOOKING("brand_booking", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_DEUTSCHE_BAHN("brand_deutsche_bahn", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_ESSO("brand_esso", TransactionBrandDomain.FUEL),
    BRAND_EUROPCAR("brand_europcar", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_EUROWINGS("brand_eurowings", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_FLIXBUS("brand_flixbus", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_FORD("brand_ford", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_HEM("brand_hem", TransactionBrandDomain.FUEL),
    BRAND_HYUNDAI("brand_hyundai", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_IONITY("brand_ionity", TransactionBrandDomain.FUEL),
    BRAND_JET("brand_jet", TransactionBrandDomain.FUEL),
    BRAND_LUFTHANSA("brand_lufthansa", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_MERCEDES("brand_mercedes", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_OPEL("brand_opel", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_RYANAIR("brand_ryanair", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_SIXT("brand_sixt", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_TESLA("brand_tesla", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_TOTALENERGIES("brand_totalenergies", TransactionBrandDomain.FUEL),
    BRAND_TOYOTA("brand_toyota", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_TUI("brand_tui", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_UBER("brand_uber", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_VOLKSWAGEN("brand_volkswagen", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_SKODA("brand_skoda", TransactionBrandDomain.TRAVEL_MOBILITY),
    BRAND_INTERSPORT("brand_intersport", TransactionBrandDomain.SPORT),
    BRAND_JACK_WOLFSKIN("brand_jack_wolfskin", TransactionBrandDomain.SPORT),
    BRAND_NIKE("brand_nike", TransactionBrandDomain.SPORT),
    BRAND_PRIMARK("brand_primark", TransactionBrandDomain.FASHION),
    BRAND_PUMA("brand_puma", TransactionBrandDomain.SPORT),
    BRAND_NORTH_FACE("brand_north_face", TransactionBrandDomain.SPORT),
    BRAND_CHECK24("brand_check24", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_CYBERPORT("brand_cyberport", TransactionBrandDomain.ELECTRONICS),
    BRAND_GALAXUS("brand_galaxus", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_IDEALO("brand_idealo", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_NOTEBOOKSBILLIGER("brand_notebooksbilliger", TransactionBrandDomain.ELECTRONICS),
    BRAND_SHEIN("brand_shein", TransactionBrandDomain.FASHION),
    BRAND_TEMU("brand_temu", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_VINTED("brand_vinted", TransactionBrandDomain.FASHION),
    BRAND_DPD("brand_dpd", TransactionBrandDomain.POST),
    BRAND_FEDEX("brand_fedex", TransactionBrandDomain.POST),
    BRAND_GLS("brand_gls", TransactionBrandDomain.POST),
    BRAND_UPS("brand_ups", TransactionBrandDomain.POST),
    BRAND_ARD_MEDIATHEK("brand_ard_mediathek", TransactionBrandDomain.STREAMING),
    BRAND_AUDIBLE("brand_audible", TransactionBrandDomain.STREAMING),
    BRAND_DAZN("brand_dazn", TransactionBrandDomain.STREAMING),
    BRAND_DEEZER("brand_deezer", TransactionBrandDomain.STREAMING),
    BRAND_DISNEY_PLUS("brand_disney_plus", TransactionBrandDomain.STREAMING),
    BRAND_JOYN("brand_joyn", TransactionBrandDomain.STREAMING),
    BRAND_NETFLIX("brand_netflix", TransactionBrandDomain.STREAMING),
    BRAND_PARAMOUNT_PLUS("brand_paramount_plus", TransactionBrandDomain.STREAMING),
    BRAND_RTL_PLUS("brand_rtl_plus", TransactionBrandDomain.STREAMING),
    BRAND_SPOTIFY("brand_spotify", TransactionBrandDomain.STREAMING),
    BRAND_TWITCH("brand_twitch", TransactionBrandDomain.STREAMING),
    BRAND_WOW_SKY("brand_wow_sky", TransactionBrandDomain.STREAMING),
    BRAND_ZDF_MEDIATHEK("brand_zdf_mediathek", TransactionBrandDomain.STREAMING),
    BRAND_DENNS("brand_denns", TransactionBrandDomain.GENERAL_RETAIL),
    BRAND_FUTTERHAUS("brand_futterhaus", TransactionBrandDomain.PET),
    BRAND_APPLE("brand_apple", TransactionBrandDomain.ELECTRONICS),
    BRAND_ASUS("brand_asus", TransactionBrandDomain.ELECTRONICS),
    BRAND_BOSCH("brand_bosch", TransactionBrandDomain.ELECTRONICS),
    BRAND_BRAUN("brand_braun", TransactionBrandDomain.ELECTRONICS),
    BRAND_CANON("brand_canon", TransactionBrandDomain.ELECTRONICS),
    BRAND_DELL("brand_dell", TransactionBrandDomain.ELECTRONICS),
    BRAND_DYSON("brand_dyson", TransactionBrandDomain.ELECTRONICS),
    BRAND_GOOGLE("brand_google", TransactionBrandDomain.ELECTRONICS),
    BRAND_HP("brand_hp", TransactionBrandDomain.ELECTRONICS),
    BRAND_LENOVO("brand_lenovo", TransactionBrandDomain.ELECTRONICS),
    BRAND_LG("brand_lg", TransactionBrandDomain.ELECTRONICS),
    BRAND_LOGITECH("brand_logitech", TransactionBrandDomain.ELECTRONICS),
    BRAND_MICROSOFT("brand_microsoft", TransactionBrandDomain.ELECTRONICS),
    BRAND_MIELE("brand_miele", TransactionBrandDomain.ELECTRONICS),
    BRAND_NINTENDO("brand_nintendo", TransactionBrandDomain.ELECTRONICS),
    BRAND_PHILIPS("brand_philips", TransactionBrandDomain.ELECTRONICS),
    BRAND_SAMSUNG("brand_samsung", TransactionBrandDomain.ELECTRONICS),
    BRAND_SIEMENS("brand_siemens", TransactionBrandDomain.ELECTRONICS),
    BRAND_SONY("brand_sony", TransactionBrandDomain.ELECTRONICS),
    BRAND_XIAOMI("brand_xiaomi", TransactionBrandDomain.ELECTRONICS),
    BRAND_1UND1("brand_1und1", TransactionBrandDomain.TELECOM),
    BRAND_BLAU("brand_blau", TransactionBrandDomain.TELECOM),
    BRAND_CONGSTAR("brand_congstar", TransactionBrandDomain.TELECOM),
    BRAND_FACEBOOK("brand_facebook", TransactionBrandDomain.TELECOM),
    BRAND_FREENET("brand_freenet", TransactionBrandDomain.TELECOM),
    BRAND_INSTAGRAM("brand_instagram", TransactionBrandDomain.TELECOM),
    BRAND_KLARMOBIL("brand_klarmobil", TransactionBrandDomain.TELECOM),
    BRAND_LINKEDIN("brand_linkedin", TransactionBrandDomain.TELECOM),
    BRAND_O2("brand_o2", TransactionBrandDomain.TELECOM),
    BRAND_PINTEREST("brand_pinterest", TransactionBrandDomain.TELECOM),
    BRAND_REDDIT("brand_reddit", TransactionBrandDomain.TELECOM),
    BRAND_SIGNAL("brand_signal", TransactionBrandDomain.TELECOM),
    BRAND_SNAPCHAT("brand_snapchat", TransactionBrandDomain.TELECOM),
    BRAND_TELEGRAM("brand_telegram", TransactionBrandDomain.TELECOM),
    BRAND_TELEKOM("brand_telekom", TransactionBrandDomain.TELECOM),
    BRAND_TIKTOK("brand_tiktok", TransactionBrandDomain.TELECOM),
    BRAND_VODAFONE("brand_vodafone", TransactionBrandDomain.TELECOM),
    BRAND_WHATSAPP("brand_whatsapp", TransactionBrandDomain.TELECOM),
    BRAND_X_TWITTER("brand_x_twitter", TransactionBrandDomain.TELECOM),
    BRAND_YOUTUBE("brand_youtube", TransactionBrandDomain.TELECOM),
    BRAND_ALLIANZ("brand_allianz", TransactionBrandDomain.INSURANCE),
    BRAND_AOK("brand_aok", TransactionBrandDomain.INSURANCE),
    BRAND_AXA("brand_axa", TransactionBrandDomain.INSURANCE),
    BRAND_BARMER("brand_barmer", TransactionBrandDomain.INSURANCE),
    BRAND_DAK("brand_dak", TransactionBrandDomain.INSURANCE),
    BRAND_DEBEKA("brand_debeka", TransactionBrandDomain.INSURANCE),
    BRAND_ERGO("brand_ergo", TransactionBrandDomain.INSURANCE),
    BRAND_GENERALI("brand_generali", TransactionBrandDomain.INSURANCE),
    BRAND_HUK_COBURG("brand_huk_coburg", TransactionBrandDomain.INSURANCE),
    BRAND_TK("brand_tk", TransactionBrandDomain.INSURANCE),

    // 9. Alltagsinstitutionen, Verträge, Wohnen, Energie & Behörden (81)
    BRAND_GLOBUS_BAUMARKT("brand_globus_baumarkt", TransactionBrandDomain.DIY),
    BRAND_HUK24("brand_huk24", TransactionBrandDomain.INSURANCE),
    BRAND_PLAYSTATION("brand_playstation", TransactionBrandDomain.ELECTRONICS),
    BRAND_HELLWEG("brand_hellweg", TransactionBrandDomain.DIY),
    BRAND_SONDERPREIS_BAUMARKT("brand_sonderpreis_baumarkt", TransactionBrandDomain.DIY),
    BRAND_BAYWA("brand_baywa", TransactionBrandDomain.DIY),
    BRAND_WUERTH("brand_wuerth", TransactionBrandDomain.DIY),
    BRAND_BONPRIX("brand_bonprix", TransactionBrandDomain.FASHION),
    BRAND_ASOS("brand_asos", TransactionBrandDomain.FASHION),
    BRAND_SNIPES("brand_snipes", TransactionBrandDomain.FASHION),
    BRAND_ESPRIT("brand_esprit", TransactionBrandDomain.FASHION),
    BRAND_SOLIVER("brand_soliver", TransactionBrandDomain.FASHION),
    BRAND_TOM_TAILOR("brand_tom_tailor", TransactionBrandDomain.FASHION),
    BRAND_WELTBILD("brand_weltbild", TransactionBrandDomain.BOOKS_MEDIA),
    BRAND_SPORTSCHECK("brand_sportscheck", TransactionBrandDomain.SPORT),
    BRAND_IDEE_CREATIVMARKT("brand_idee_creativmarkt", TransactionBrandDomain.BOOKS_MEDIA),
    BRAND_BOESNER("brand_boesner", TransactionBrandDomain.BOOKS_MEDIA),
    BRAND_THOMANN("brand_thomann", TransactionBrandDomain.BOOKS_MEDIA),
    BRAND_GAMESTOP("brand_gamestop", TransactionBrandDomain.ELECTRONICS),
    BRAND_STEAM("brand_steam", TransactionBrandDomain.ELECTRONICS),
    BRAND_LEGO("brand_lego", TransactionBrandDomain.BOOKS_MEDIA),
    BRAND_SMYTHS_TOYS("brand_smyths_toys", TransactionBrandDomain.BOOKS_MEDIA),
    BRAND_MCFIT("brand_mcfit", TransactionBrandDomain.SPORT),
    BRAND_CLEVER_FIT("brand_clever_fit", TransactionBrandDomain.SPORT),
    BRAND_FITX("brand_fitx", TransactionBrandDomain.SPORT),
    BRAND_CINEMAXX("brand_cinemaxx", TransactionBrandDomain.BOOKS_MEDIA),
    BRAND_DWS("brand_dws", TransactionBrandDomain.FINANCE),
    BRAND_UNION_INVESTMENT("brand_union_investment", TransactionBrandDomain.FINANCE),
    BRAND_DEKABANK("brand_dekabank", TransactionBrandDomain.FINANCE),
    BRAND_RUV("brand_ruv", TransactionBrandDomain.INSURANCE),
    BRAND_SCHWAEBISCH_HALL("brand_schwaebisch_hall", TransactionBrandDomain.FINANCE),
    BRAND_WUESTENROT("brand_wuestenrot", TransactionBrandDomain.FINANCE),
    BRAND_LBS("brand_lbs", TransactionBrandDomain.FINANCE),
    BRAND_RAISIN("brand_raisin", TransactionBrandDomain.FINANCE),
    BRAND_DRV("brand_drv", TransactionBrandDomain.FINANCE),
    BRAND_NATURSTROM("brand_naturstrom", TransactionBrandDomain.ENERGY),
    BRAND_GREEN_PLANET_ENERGY("brand_green_planet_energy", TransactionBrandDomain.ENERGY),
    BRAND_YELLO("brand_yello", TransactionBrandDomain.ENERGY),
    BRAND_EPRIMO("brand_eprimo", TransactionBrandDomain.ENERGY),
    BRAND_TIBBER("brand_tibber", TransactionBrandDomain.ENERGY),
    BRAND_OCTOPUS_ENERGY("brand_octopus_energy", TransactionBrandDomain.ENERGY),
    BRAND_MONTANA_ENERGIE("brand_montana_energie", TransactionBrandDomain.ENERGY),
    BRAND_MAINGAU("brand_maingau", TransactionBrandDomain.ENERGY),
    BRAND_GAEDEKE("brand_gaedeke", TransactionBrandDomain.FURNITURE),
    BRAND_VONOVIA("brand_vonovia", TransactionBrandDomain.FURNITURE),
    BRAND_LEG_IMMOBILIEN("brand_leg_immobilien", TransactionBrandDomain.FURNITURE),
    BRAND_TAG_IMMOBILIEN("brand_tag_immobilien", TransactionBrandDomain.FURNITURE),
    BRAND_DEUTSCHE_WOHNEN("brand_deutsche_wohnen", TransactionBrandDomain.FURNITURE),
    BRAND_WGA_DRESDEN("brand_wga_dresden", TransactionBrandDomain.FURNITURE),
    BRAND_WGJ_DRESDEN("brand_wgj_dresden", TransactionBrandDomain.FURNITURE),
    BRAND_WGS_DRESDEN("brand_wgs_dresden", TransactionBrandDomain.FURNITURE),
    BRAND_EWG_DRESDEN("brand_ewg_dresden", TransactionBrandDomain.FURNITURE),
    BRAND_WID_DRESDEN("brand_wid_dresden", TransactionBrandDomain.FURNITURE),
    BRAND_IMMOSCOUT24("brand_immoscout24", TransactionBrandDomain.FURNITURE),
    BRAND_IMMOWELT("brand_immowelt", TransactionBrandDomain.FURNITURE),
    BRAND_WG_GESUCHT("brand_wg_gesucht", TransactionBrandDomain.FURNITURE),
    BRAND_ISTA("brand_ista", TransactionBrandDomain.ENERGY),
    BRAND_TECHEM("brand_techem", TransactionBrandDomain.ENERGY),
    BRAND_BRUNATA_METRONA("brand_brunata_metrona", TransactionBrandDomain.ENERGY),
    BRAND_DOMCURA("brand_domcura", TransactionBrandDomain.INSURANCE),
    BRAND_DEVK("brand_devk", TransactionBrandDomain.INSURANCE),
    BRAND_SIGNAL_IDUNA("brand_signal_iduna", TransactionBrandDomain.INSURANCE),
    BRAND_GOTHAER("brand_gothaer", TransactionBrandDomain.INSURANCE),
    BRAND_PROVINZIAL("brand_provinzial", TransactionBrandDomain.INSURANCE),
    BRAND_SV_SACHSEN("brand_sv_sachsen", TransactionBrandDomain.INSURANCE),
    BRAND_COSMOSDIREKT("brand_cosmosdirekt", TransactionBrandDomain.INSURANCE),
    BRAND_DA_DIREKT("brand_da_direkt", TransactionBrandDomain.INSURANCE),
    BRAND_GETSAFE("brand_getsafe", TransactionBrandDomain.INSURANCE),
    BRAND_CLARK("brand_clark", TransactionBrandDomain.INSURANCE),
    BRAND_IKK_CLASSIC("brand_ikk_classic", TransactionBrandDomain.INSURANCE),
    BRAND_BEITRAGSSERVICE("brand_beitragsservice", TransactionBrandDomain.AUTHORITY),
    BRAND_ELSTER("brand_elster", TransactionBrandDomain.AUTHORITY),
    BRAND_ARBEITSAGENTUR("brand_arbeitsagentur", TransactionBrandDomain.AUTHORITY),
    BRAND_JOBCENTER("brand_jobcenter", TransactionBrandDomain.AUTHORITY),
    BRAND_FAMILIENKASSE("brand_familienkasse", TransactionBrandDomain.AUTHORITY),
    BRAND_ZOLL("brand_zoll", TransactionBrandDomain.AUTHORITY),
    BRAND_KBA("brand_kba", TransactionBrandDomain.AUTHORITY),
    BRAND_BAMF("brand_bamf", TransactionBrandDomain.AUTHORITY),
    BRAND_IHK_HWK("brand_ihk_hwk", TransactionBrandDomain.AUTHORITY),
    BRAND_STADTREINIGUNG("brand_stadtreinigung", TransactionBrandDomain.AUTHORITY),
    BRAND_STADTENTWAESSERUNG("brand_stadtentwaesserung", TransactionBrandDomain.AUTHORITY),

    // Themen- & Kategorie-Icons
    TOPIC_CAT_PETS("topic_cat"),
    TOPIC_GROCERIES("mat_shopping_cart"),
    TOPIC_FUEL("mat_local_gas_station"),
    TOPIC_CAR("mat_directions_car"),
    TOPIC_HOME_RENT("mat_home"),
    TOPIC_UTILITIES_POWER("mat_bolt"),
    TOPIC_WATER("mat_water_drop"),
    TOPIC_INTERNET_PHONE("mat_wifi"),
    TOPIC_SUBSCRIPTIONS("mat_subscriptions"),
    TOPIC_SALARY_INCOME("mat_account_balance_wallet"),
    TOPIC_BAKERY_CAFE("mat_bakery_dining"),
    TOPIC_RESTAURANT("mat_restaurant"),
    TOPIC_HEALTH("mat_medical_services"),
    TOPIC_CLOTHING("mat_checkroom"),
    TOPIC_TRAVEL_TRANSIT("mat_flight"),
    TOPIC_GIFT("mat_card_giftcard"),
    TOPIC_INSURANCE_FINANCE("mat_account_balance"),
    TOPIC_POST_SHIPPING("mat_local_shipping"),
    TOPIC_BEAUTY_HAIR("mat_content_cut"),
    TOPIC_FITNESS_SPORT("mat_fitness_center"),
    TOPIC_LEISURE_HOBBY("mat_confirmation_number"),
    TOPIC_DIY_GARDEN("mat_handyman"),
    TOPIC_ELECTRONICS("mat_devices"),
    TOPIC_KIDS_SCHOOL("mat_child_care"),
    TOPIC_CASH_TRANSFER("mat_savings"),

    // Fallbacks
    FALLBACK_INCOME("mat_trending_up"),
    FALLBACK_EXPENSE("mat_receipt_long");

    val isBrand: Boolean get() = brandDomain != null

    companion object {
        private val byKeyMap: Map<String, TransactionIconType> by lazy {
            entries.associateBy { it.key }
        }

        fun byKey(key: String): TransactionIconType? = byKeyMap[key]
    }
}

/**
 * Wo eine benutzerdefinierte Icon-Regel greifen soll.
 */
enum class IconRuleTarget(val label: String) {
    BOTH("Zweck & Notiz"),
    ZWECK_ONLY("Nur Zweck"),
    NOTIZ_ONLY("Nur Notiz");

    companion object {
        fun fromNameOrDefault(raw: String?): IconRuleTarget {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BOTH
        }
    }
}

/**
 * Benutzerdefinierte Zuordnungsregel: ordnet einem Stichwort ein beliebiges der 250+ Offline-Icons
 * sowie optional eine benutzerdefinierte Farbe (`#RRGGBB`) zu.
 */
data class CustomTransactionIconRule(
    val id: String = UUID.randomUUID().toString(),
    val keyword: String,
    val iconKey: String,
    val colorHex: String? = null,
    val target: IconRuleTarget = IconRuleTarget.BOTH
) {
    /**
     * Alle zugeordneten Zwecke & Stichwörter dieser Regel (komma-/semikolon-/zeilengetrennt).
     */
    val keywordsList: List<String>
        get() = TransactionIconRuleState.parseKeywords(keyword)
}

/**
 * Final aufgelöstes visuelles Ergebnis für eine Buchung (Icon-Key + optionale Wunschfarbe).
 */
data class ResolvedTransactionIcon(
    val iconKey: String,
    val customColorHex: String? = null
)

/**
 * Globaler Live-State & persistente Speicherung aller benutzerdefinierten Transaktions-Icon-Regeln
 * in `EasyLifePreferences` (ohne DB-Schema-Änderung, 100 % backup-kompatibel).
 */
object TransactionIconRuleState {
    const val KEY_CUSTOM_ICON_RULES = "Custom_Transaction_Icon_Rules_V1"

    private val _rules = MutableStateFlow<List<CustomTransactionIconRule>>(emptyList())
    val rules: StateFlow<List<CustomTransactionIconRule>> = _rules.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val raw = prefs.getString(KEY_CUSTOM_ICON_RULES, null)
        _rules.value = deserializeRules(raw)
        initialized = true
    }

    fun ensureInitialized(context: Context) {
        if (!initialized) init(context)
    }

    fun upsertRule(context: Context, rule: CustomTransactionIconRule) {
        val parsedKeywords = parseKeywords(rule.keyword)
        val cleanKeyword = formatKeywords(parsedKeywords)
        if (cleanKeyword.isEmpty() || rule.iconKey.isBlank()) return
        val normalizedColor = normalizeHexColor(rule.colorHex)
        val sanitized = rule.copy(
            keyword = cleanKeyword,
            colorHex = normalizedColor
        )
        val updated = _rules.value
            .filterNot { it.id == sanitized.id }
            .plus(sanitized)
            .sortedBy { it.keyword.lowercase(Locale.GERMAN) }
        saveAll(context, updated)
    }

    /**
     * Zerlegt eine Eingabe mit einem oder mehreren Zwecken/Stichwörtern (getrennt durch
     * Komma, Semikolon oder Zeilenumbruch) in eine bereinigte, duplikatfreie Liste.
     */
    fun parseKeywords(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        val seen = HashSet<String>()
        val result = mutableListOf<String>()
        raw.split(',', ';', '\n').forEach { token ->
            val clean = token.trim()
            if (clean.length >= 2) {
                val lower = clean.lowercase(Locale.GERMAN)
                if (seen.add(lower)) {
                    result.add(clean)
                }
            }
        }
        return result
    }

    fun formatKeywords(keywords: List<String>): String {
        val seen = HashSet<String>()
        val cleaned = mutableListOf<String>()
        keywords.forEach { kw ->
            val trimmed = kw.trim()
            if (trimmed.length >= 2 && seen.add(trimmed.lowercase(Locale.GERMAN))) {
                cleaned.add(trimmed)
            }
        }
        return cleaned.joinToString(", ")
    }

    fun deleteRule(context: Context, ruleId: String) {
        val updated = _rules.value.filterNot { it.id == ruleId }
        saveAll(context, updated)
    }

    fun deleteAll(context: Context) {
        saveAll(context, emptyList())
    }

    private fun saveAll(context: Context, updated: List<CustomTransactionIconRule>) {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        prefs.edit().putString(KEY_CUSTOM_ICON_RULES, serializeRules(updated)).apply()
        _rules.value = updated
        initialized = true
    }

    fun normalizeHexColor(raw: String?): String? {
        val cleaned = raw?.trim()?.removePrefix("#")?.uppercase(Locale.US) ?: return null
        if (cleaned.length != 6 || !cleaned.all { it in '0'..'9' || it in 'A'..'F' }) return null
        return "#$cleaned"
    }

    fun serializeRules(rules: List<CustomTransactionIconRule>): String {
        return rules.joinToString("\n") { r ->
            listOf(
                encodeField(r.id),
                encodeField(r.keyword),
                encodeField(r.iconKey),
                encodeField(r.colorHex.orEmpty()),
                encodeField(r.target.name)
            ).joinToString("|")
        }
    }

    fun deserializeRules(raw: String?): List<CustomTransactionIconRule> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 5) return@mapNotNull null
                val id = decodeField(parts[0]).ifBlank { UUID.randomUUID().toString() }
                val keyword = decodeField(parts[1]).trim()
                val iconKey = decodeField(parts[2]).trim()
                val colorHex = normalizeHexColor(decodeField(parts[3]))
                val target = IconRuleTarget.fromNameOrDefault(decodeField(parts[4]))
                if (keyword.isEmpty() || iconKey.isEmpty()) return@mapNotNull null
                CustomTransactionIconRule(
                    id = id,
                    keyword = keyword,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    target = target
                )
            }
            .toList()
    }

    private fun encodeField(value: String): String = URLEncoder.encode(value, "UTF-8")
    private fun decodeField(value: String): String = try {
        URLDecoder.decode(value, "UTF-8")
    } catch (_: Exception) {
        value
    }
}

/**
 * Reine, offline arbeitende & isoliert testbare Zuordnungslogik, die aus Zweck und Notiz
 * einer Transaktion das passendste Marken- oder Themen-Icon bestimmt.
 */
object TransactionIconResolver {

    private data class PatternRule(
        val regex: Regex,
        val icon: TransactionIconType
    )

    private val brandRules: List<PatternRule> = listOf(
        // Spezifische Untermarken zuerst (vor Dachmarken wie Amazon, Apple, Google, Uber, eBay, Post)
        PatternRule(Regex("\\bglobus\\s*baumarkt\\b|\\bglobus\\s*fachm[aä]rkte\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_GLOBUS_BAUMARKT),
        PatternRule(Regex("\\bhuk\\s*24\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HUK24),
        PatternRule(Regex("\\bplaystation\\b|\\bpsn\\b|\\bps\\s*store\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PLAYSTATION),
        PatternRule(Regex("\\b(?:amazon\\s*)?prime\\s*video\\b|\\bprimevideo\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PRIME_VIDEO),
        PatternRule(Regex("\\bamazon\\s*logistics\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_AMAZON_LOGISTICS),
        PatternRule(Regex("\\bapple\\s*pay\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_APPLE_PAY),
        PatternRule(Regex("\\bapple\\s*music\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_APPLE_MUSIC),
        PatternRule(Regex("\\bapple\\s*tv\\+?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_APPLE_TV),
        PatternRule(Regex("\\bgoogle\\s*pay\\b|\\bgpay\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_GOOGLE_PAY),
        PatternRule(Regex("\\buber\\s*eats\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_UBER_EATS),
        PatternRule(Regex("\\b(?:ebay\\s*)?kleinanzeigen\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_KLEINANZEIGEN),
        PatternRule(Regex("\\bpostbank\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_POSTBANK),
        // Supermärkte & Discounter
        PatternRule(Regex("\\bkaufland\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_KAUFLAND),
        PatternRule(Regex("\\brewe\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_REWE),
        PatternRule(Regex("\\blidl\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_LIDL),
        PatternRule(Regex("\\baldi\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ALDI),
        PatternRule(Regex("\\bedeka\\b|\\be-?center\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_EDEKA),
        PatternRule(Regex("\\bnetto\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_NETTO),
        PatternRule(Regex("\\bpenny\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PENNY),
        PatternRule(Regex("\\bnorma\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_NORMA),
        PatternRule(Regex("\\bglobus\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_GLOBUS),
        PatternRule(Regex("\\balnatura\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ALNATURA),
        PatternRule(Regex("\\bmarktkauf\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MARKTKAUF),
        PatternRule(Regex("\\btegut\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TEGUT),

        // Drogerie, Parfümerie & Optik
        PatternRule(Regex("\\bdm[-\\s]*drogerie(?:\\s*markt)?\\b|\\bdm\\s+markt\\b|\\bdm\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DM),
        PatternRule(Regex("\\brossmann\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ROSSMANN),
        PatternRule(Regex("\\bm[uü]ller\\s*(?:drogerie|markt)\\b|^\\s*m[uü]ller\\s*$", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MUELLER),
        PatternRule(Regex("\\bbudni(?:kowsky)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BUDNI),
        PatternRule(Regex("\\bdouglas\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DOUGLAS),
        PatternRule(Regex("\\bfielmann\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_FIELMANN),

        // Elektronik
        PatternRule(Regex("\\bmedia\\s*markt\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MEDIAMARKT),
        PatternRule(Regex("\\bsaturn\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SATURN),
        PatternRule(Regex("\\bexpert\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_EXPERT),
        PatternRule(Regex("\\beuronics\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_EURONICS),

        // Mode, Schuhe, Schmuck & Sport
        PatternRule(Regex("\\bh\\s*&\\s*m\\b|\\bhennes\\s*&\\s*mauritz\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HM),
        PatternRule(Regex("\\bc\\s*&\\s*a\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_CA),
        PatternRule(Regex("\\bpeek\\s*&\\s*cloppenburg\\b|\\bp\\s*&\\s*c\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PEEK_CLOPPENBURG),
        PatternRule(Regex("\\bzalando\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ZALANDO),
        PatternRule(Regex("\\babout\\s*you\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ABOUT_YOU),
        PatternRule(Regex("\\bdeichmann\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DEICHMANN),
        PatternRule(Regex("\\bzara\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ZARA),
        PatternRule(Regex("\\bmango\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MANGO),
        PatternRule(Regex("\\bnew\\s*yorker\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_NEW_YORKER),
        PatternRule(Regex("\\btakko\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TAKKO),
        PatternRule(Regex("\\bernsting'?s(?:\\s*family)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ERNSTINGS),
        PatternRule(Regex("\\bkik\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_KIK),
        PatternRule(Regex("\\bfoot\\s*locker\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_FOOT_LOCKER),
        PatternRule(Regex("\\bjd\\s*sports\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_JD_SPORTS),
        PatternRule(Regex("\\badidas\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ADIDAS),
        PatternRule(Regex("\\bdecathlon\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DECATHLON),
        PatternRule(Regex("\\bchrist\\s*(?:juwelier|uhren)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_CHRIST),

        // Möbel, Baumarkt & Non-Food
        PatternRule(Regex("\\bikea\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_IKEA),
        PatternRule(Regex("\\bh[oö]ffner\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HOEFFNER),
        PatternRule(Regex("\\bxxxlutz\\b|\\blutz\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_XXXLUTZ),
        PatternRule(Regex("\\bpoco\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_POCO),
        PatternRule(Regex("\\broller\\s*m[oö]bel\\b|^\\s*roller\\s*$", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ROLLER),
        PatternRule(Regex("\\bbauhaus\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BAUHAUS),
        PatternRule(Regex("\\bobi\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_OBI),
        PatternRule(Regex("\\bhornbach\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HORNBACH),
        PatternRule(Regex("\\btoom\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TOOM),
        PatternRule(Regex("\\bhagebau(?:markt)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HAGEBAU),
        PatternRule(Regex("\\baction\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ACTION),
        PatternRule(Regex("\\btedi\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TEDI),
        PatternRule(Regex("\\bnanu[-\\s]*nana\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_NANU_NANA),
        PatternRule(Regex("\\bwoolworth\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_WOOLWORTH),

        // E-Commerce, Buch, Warenhaus & Tierbedarf
        PatternRule(Regex("\\bamazon\\b|\\bamzn\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_AMAZON),
        PatternRule(Regex("\\botto(?:\\.de)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_OTTO),
        PatternRule(Regex("\\bebay\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_EBAY),
        PatternRule(Regex("\\btchibo\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TCHIBO),
        PatternRule(Regex("\\bthalia\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_THALIA),
        PatternRule(Regex("\\bhugendubel\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HUGENDUBEL),
        PatternRule(Regex("\\bgaleria\\b|\\bkaufhof\\b|\\bkarstadt\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_GALERIA),
        PatternRule(Regex("\\bfressnapf\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_FRESSNAPF),

        // Post, Tanken, Gastronomie, Gesundheit & Bank
        PatternRule(Regex("\\bdeutsche\\s*post\\b|\\bpostfiliale\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DEUTSCHE_POST),
        PatternRule(Regex("\\bdhl\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DHL),
        PatternRule(Regex("\\bhermes\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HERMES),
        PatternRule(Regex("\\baral\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ARAL),
        PatternRule(Regex("\\bshell\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SHELL),
        PatternRule(Regex("\\bmcdonald'?s?\\b|\\bmc\\s*donald'?s?\\b|\\bm[aä]cces\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MCDONALDS),
        PatternRule(Regex("\\bburger\\s*king\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BURGER_KING),
        PatternRule(Regex("\\blieferando\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_LIEFERANDO),
        PatternRule(Regex("\\bapotheke\\w*\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_APOTHEKE),
        PatternRule(Regex("\\bpaypal\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PAYPAL),
        PatternRule(Regex("\\bsparkasse\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SPARKASSE),
        PatternRule(Regex("\\bvolksbank\\b|\\braiffeisenbank\\b|\\bvr[-\\s]?bank\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_VOLKSBANK),

        // Erweiterte Alltagsmarken & Unternehmen (Energie, Banken, Kosmetik, Gastro, Mobilität, Streaming, Telekom, Versicherungen)
        PatternRule(Regex("\\be\\.on\\b|\\beon\\s*(?:strom|gas|energie)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_EON),
        PatternRule(Regex("\\benbw\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ENBW),
        PatternRule(Regex("\\bjysk\\b|\\bd[aä]nisches\\s*bettenlager\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_JYSK),
        PatternRule(Regex("\\blichtblick\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_LICHTBLICK),
        PatternRule(Regex("\\brwe\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_RWE),
        PatternRule(Regex("\\bsachsenenergie\\b|\\bsachsen\\s*energie\\b|\\bdrewag\\b|\\benso\\b|\\bstadtwerke\\s*dresden\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SACHSENENERGIE),
        PatternRule(Regex("\\bvattenfall\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_VATTENFALL),
        PatternRule(Regex("\\bamerican\\s*express\\b|\\bamex\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_AMERICAN_EXPRESS),
        PatternRule(Regex("\\bcomdirect\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_COMDIRECT),
        PatternRule(Regex("\\bcommerzbank\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_COMMERZBANK),
        PatternRule(Regex("\\bconsorsbank\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_CONSORSBANK),
        PatternRule(Regex("\\bdeutsche\\s*bank\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DEUTSCHE_BANK),
        PatternRule(Regex("\\bdkb\\b|\\bdeutsche\\s*kreditbank\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DKB),
        PatternRule(Regex("\\bing[-\\s]?diba\\b|\\bing\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ING),
        PatternRule(Regex("\\bklarna\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_KLARNA),
        PatternRule(Regex("\\bmaster\\s*card\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MASTERCARD),
        PatternRule(Regex("\\bn26\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_N26),
        PatternRule(Regex("\\brevolut\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_REVOLUT),
        PatternRule(Regex("\\bscalable(?:\\s*capital)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SCALABLE_CAPITAL),
        PatternRule(Regex("\\btrade\\s*republic\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TRADE_REPUBLIC),
        PatternRule(Regex("\\bvisa\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_VISA),
        PatternRule(Regex("\\bcolgate\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_COLGATE),
        PatternRule(Regex("\\bl['’]?or[eé]al\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_LOREAL),
        PatternRule(Regex("\\bnivea\\b|\\bbeiersdorf\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_NIVEA),
        PatternRule(Regex("\\boral[-\\s]?b\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ORAL_B),
        PatternRule(Regex("\\bpampers\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PAMPERS),
        PatternRule(Regex("\\bpersil\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PERSIL),
        PatternRule(Regex("\\brituals\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_RITUALS),
        PatternRule(Regex("\\bschwarzkopf\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SCHWARZKOPF),
        PatternRule(Regex("\\bcoca[-\\s]?cola\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_COCA_COLA),
        PatternRule(Regex("\\bdomino'?s(?:\\s*pizza)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DOMINOS),
        PatternRule(Regex("\\bdr\\.?\\s*oetker\\b|\\boetker\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DR_OETKER),
        PatternRule(Regex("\\bferrero\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_FERRERO),
        PatternRule(Regex("\\bharibo\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HARIBO),
        PatternRule(Regex("\\bhello\\s*fresh\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HELLOFRESH),
        PatternRule(Regex("\\bkfc\\b|\\bkentucky\\s*fried\\s*chicken\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_KFC),
        PatternRule(Regex("\\bmelitta\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MELITTA),
        PatternRule(Regex("\\bmilka\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MILKA),
        PatternRule(Regex("\\bnestl[eé]\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_NESTLE),
        PatternRule(Regex("\\bnordsee\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_NORDSEE),
        PatternRule(Regex("\\bpepsi(?:co)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PEPSICO),
        PatternRule(Regex("\\bred\\s*bull\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_RED_BULL),
        PatternRule(Regex("\\britter\\s*sport\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_RITTER_SPORT),
        PatternRule(Regex("\\bstarbucks\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_STARBUCKS),
        PatternRule(Regex("\\bsubway\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SUBWAY),
        PatternRule(Regex("\\bwolt\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_WOLT),
        PatternRule(Regex("\\badac\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ADAC),
        PatternRule(Regex("\\bairbnb\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_AIRBNB),
        PatternRule(Regex("\\baudi\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_AUDI),
        PatternRule(Regex("\\bbmw\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BMW),
        PatternRule(Regex("\\bbolt\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BOLT),
        PatternRule(Regex("\\bbooking(?:\\.com)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BOOKING),
        PatternRule(Regex("\\bdeutsche\\s*bahn\\b|\\bdb\\s*(?:navigator|ticket|regio|fernverkehr|abo)\\b|\\bbahncard\\b|\\bdb\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DEUTSCHE_BAHN),
        PatternRule(Regex("\\besso\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ESSO),
        PatternRule(Regex("\\beuropcar\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_EUROPCAR),
        PatternRule(Regex("\\beurowings\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_EUROWINGS),
        PatternRule(Regex("\\bflix(?:bus|train)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_FLIXBUS),
        PatternRule(Regex("\\bford\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_FORD),
        PatternRule(Regex("\\bhem\\s*tankstelle\\b|\\bhem\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HEM),
        PatternRule(Regex("\\bhyundai\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HYUNDAI),
        PatternRule(Regex("\\bionity\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_IONITY),
        PatternRule(Regex("\\bjet\\s*tankstelle\\b|\\bjet\\s*tanken\\b|^\\s*jet\\s*$", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_JET),
        PatternRule(Regex("\\blufthansa\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_LUFTHANSA),
        PatternRule(Regex("\\bmercedes(?:[-\\s]?benz)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MERCEDES),
        PatternRule(Regex("\\bopel\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_OPEL),
        PatternRule(Regex("\\bryanair\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_RYANAIR),
        PatternRule(Regex("\\bsixt\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SIXT),
        PatternRule(Regex("\\btesla\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TESLA),
        PatternRule(Regex("\\btotal\\s*energies\\b|\\btotal\\s*tankstelle\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TOTALENERGIES),
        PatternRule(Regex("\\btoyota\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TOYOTA),
        PatternRule(Regex("\\btui\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TUI),
        PatternRule(Regex("\\buber\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_UBER),
        PatternRule(Regex("\\bvolkswagen\\b|\\bvw\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_VOLKSWAGEN),
        PatternRule(Regex("\\b[sš]koda\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SKODA),
        PatternRule(Regex("\\bintersport\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_INTERSPORT),
        PatternRule(Regex("\\bjack\\s*wolfskin\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_JACK_WOLFSKIN),
        PatternRule(Regex("\\bnike\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_NIKE),
        PatternRule(Regex("\\bprimark\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PRIMARK),
        PatternRule(Regex("\\bpuma\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PUMA),
        PatternRule(Regex("\\b(?:the\\s*)?north\\s*face\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_NORTH_FACE),
        PatternRule(Regex("\\bcheck\\s*24\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_CHECK24),
        PatternRule(Regex("\\bcyberport\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_CYBERPORT),
        PatternRule(Regex("\\bgalaxus\\b|\\bdigitec\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_GALAXUS),
        PatternRule(Regex("\\bidealo\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_IDEALO),
        PatternRule(Regex("\\bnotebooksbilliger(?:\\.de)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_NOTEBOOKSBILLIGER),
        PatternRule(Regex("\\bshein\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SHEIN),
        PatternRule(Regex("\\btemu\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TEMU),
        PatternRule(Regex("\\bvinted\\b|\\bkleiderkreisel\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_VINTED),
        PatternRule(Regex("\\bdpd\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DPD),
        PatternRule(Regex("\\bfedex\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_FEDEX),
        PatternRule(Regex("\\bgls\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_GLS),
        PatternRule(Regex("\\bups\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_UPS),
        PatternRule(Regex("\\bard(?:\\s*mediathek)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ARD_MEDIATHEK),
        PatternRule(Regex("\\baudible\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_AUDIBLE),
        PatternRule(Regex("\\bdazn\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DAZN),
        PatternRule(Regex("\\bdeezer\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DEEZER),
        PatternRule(Regex("\\bdisney\\s*\\+?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DISNEY_PLUS),
        PatternRule(Regex("\\bjoyn\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_JOYN),
        PatternRule(Regex("\\bnetflix\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_NETFLIX),
        PatternRule(Regex("\\bparamount\\s*\\+?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PARAMOUNT_PLUS),
        PatternRule(Regex("\\brtl\\s*\\+\\b|\\brtl\\s*plus\\b|\\btvnow\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_RTL_PLUS),
        PatternRule(Regex("\\bspotify\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SPOTIFY),
        PatternRule(Regex("\\btwitch\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TWITCH),
        PatternRule(Regex("\\bsky\\b|\\bwow\\s*(?:tv|sky|abo|filme|serien|sport)\\b|^\\s*wow\\s*$", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_WOW_SKY),
        PatternRule(Regex("\\bzdf(?:\\s*mediathek)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ZDF_MEDIATHEK),
        PatternRule(Regex("\\bdenn'?s\\b|\\bdennree\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DENNS),
        PatternRule(Regex("\\bfutterhaus\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_FUTTERHAUS),
        PatternRule(Regex("\\bapple\\b|\\bicloud\\b|\\biphone\\b|\\bipad\\b|\\bmacbook\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_APPLE),
        PatternRule(Regex("\\basus\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ASUS),
        PatternRule(Regex("\\bbosch\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BOSCH),
        PatternRule(Regex("\\bbraun\\s+(?:rasierer|epilierer|bart|shaver|elektro|ger[aä]t|k[uü]che|stabmixer)\\b|^\\s*braun\\s*$", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BRAUN),
        PatternRule(Regex("\\bcanon\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_CANON),
        PatternRule(Regex("\\bdell\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DELL),
        PatternRule(Regex("\\bdyson\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DYSON),
        PatternRule(Regex("\\bgoogle\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_GOOGLE),
        PatternRule(Regex("\\bhp\\b|\\bhewlett[-\\s]?packard\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HP),
        PatternRule(Regex("\\blenovo\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_LENOVO),
        PatternRule(Regex("\\blg\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_LG),
        PatternRule(Regex("\\blogitech\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_LOGITECH),
        PatternRule(Regex("\\bmicrosoft\\b|\\bxbox\\b|\\boffice\\s*365\\b|\\bonedrive\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MICROSOFT),
        PatternRule(Regex("\\bmiele\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MIELE),
        PatternRule(Regex("\\bnintendo\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_NINTENDO),
        PatternRule(Regex("\\bphilips\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PHILIPS),
        PatternRule(Regex("\\bsamsung\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SAMSUNG),
        PatternRule(Regex("\\bsiemens\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SIEMENS),
        PatternRule(Regex("\\bsony\\b|\\bplaystation\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SONY),
        PatternRule(Regex("\\bxiaomi\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_XIAOMI),
        PatternRule(Regex("\\b1\\s*(?:&|und)\\s*1\\b|\\b1und1\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_1UND1),
        PatternRule(Regex("\\bblau\\.de\\b|\\bblau\\s*mobilfunk\\b|\\bmein\\s*blau\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BLAU),
        PatternRule(Regex("\\bcongstar\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_CONGSTAR),
        PatternRule(Regex("\\bfacebook\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_FACEBOOK),
        PatternRule(Regex("\\bfreenet\\b|\\bmobilcom\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_FREENET),
        PatternRule(Regex("\\binstagram\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_INSTAGRAM),
        PatternRule(Regex("\\bklarmobil\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_KLARMOBIL),
        PatternRule(Regex("\\blinkedin\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_LINKEDIN),
        PatternRule(Regex("\\bo2\\b|\\btelef[oó]nica\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_O2),
        PatternRule(Regex("\\bpinterest\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PINTEREST),
        PatternRule(Regex("\\breddit\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_REDDIT),
        PatternRule(Regex("\\bsignal\\s*(?:messenger|app|spende)\\b|^\\s*signal\\s*$", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SIGNAL),
        PatternRule(Regex("\\bsnapchat\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SNAPCHAT),
        PatternRule(Regex("\\btelegram\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TELEGRAM),
        PatternRule(Regex("\\btelekom\\b|\\bmagenta\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TELEKOM),
        PatternRule(Regex("\\btiktok\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TIKTOK),
        PatternRule(Regex("\\bvodafone\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_VODAFONE),
        PatternRule(Regex("\\bwhatsapp\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_WHATSAPP),
        PatternRule(Regex("\\btwitter\\b|\\bx\\.com\\b|\\bx\\s+(?:premium|abo)\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_X_TWITTER),
        PatternRule(Regex("\\byoutube\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_YOUTUBE),
        PatternRule(Regex("\\ballianz\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ALLIANZ),
        PatternRule(Regex("\\baok\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_AOK),
        PatternRule(Regex("\\baxa\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_AXA),
        PatternRule(Regex("\\bbarmer\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BARMER),
        PatternRule(Regex("\\bdak(?:[-\\s]?gesundheit)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DAK),
        PatternRule(Regex("\\bdebeka\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DEBEKA),
        PatternRule(Regex("\\bergo\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ERGO),
        PatternRule(Regex("\\bgenerali\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_GENERALI),
        PatternRule(Regex("\\bhuk(?:[-\\s]?coburg)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HUK_COBURG),
        PatternRule(Regex("\\btechniker\\s*krankenkasse\\b|\\btk\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TK),

        // Alltagsinstitutionen, Verträge, Wohnen, Energie, Versicherungen & Behörden
        PatternRule(Regex("\\bhellweg\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_HELLWEG),
        PatternRule(Regex("\\bsonderpreis\\s*baumarkt\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SONDERPREIS_BAUMARKT),
        PatternRule(Regex("\\bbaywa\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BAYWA),
        PatternRule(Regex("\\bw[uü]rth\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_WUERTH),
        PatternRule(Regex("\\bbonprix\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BONPRIX),
        PatternRule(Regex("\\basos\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ASOS),
        PatternRule(Regex("\\bsnipes\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SNIPES),
        PatternRule(Regex("\\besprit\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ESPRIT),
        PatternRule(Regex("\\bs\\.?\\s*oliver\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SOLIVER),
        PatternRule(Regex("\\btom\\s*tailor\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TOM_TAILOR),
        PatternRule(Regex("\\bweltbild\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_WELTBILD),
        PatternRule(Regex("\\bsport\\s*scheck\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SPORTSCHECK),
        PatternRule(Regex("\\bidee\\.?\\s*creativ(?:markt)?\\b|\\bidee[-\\s]?shop\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_IDEE_CREATIVMARKT),
        PatternRule(Regex("\\bboesner\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BOESNER),
        PatternRule(Regex("\\bthomann\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_THOMANN),
        PatternRule(Regex("\\bgamestop\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_GAMESTOP),
        PatternRule(Regex("\\bsteam\\b|\\bvalve\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_STEAM),
        PatternRule(Regex("\\blego\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_LEGO),
        PatternRule(Regex("\\bsmyths(?:\\s*toys)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SMYTHS_TOYS),
        PatternRule(Regex("\\bmcfit\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MCFIT),
        PatternRule(Regex("\\bclever\\s*fit\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_CLEVER_FIT),
        PatternRule(Regex("\\bfitx\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_FITX),
        PatternRule(Regex("\\bcinemaxx\\b|\\bcinestar\\b|\\buci\\s*(?:kino|kinowelt)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_CINEMAXX),
        PatternRule(Regex("\\bdws\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DWS),
        PatternRule(Regex("\\bunion\\s*investment\\b|\\buniprofirente\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_UNION_INVESTMENT),
        PatternRule(Regex("\\bdeka(?:bank|\\s*fonds|\\s*zukunftsplan)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DEKABANK),
        PatternRule(Regex("\\br\\s*\\+\\s*v\\b|\\bruv\\s*versicherung\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_RUV),
        PatternRule(Regex("\\bschw[aä]bisch\\s*hall\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SCHWAEBISCH_HALL),
        PatternRule(Regex("\\bw[uü]stenrot\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_WUESTENROT),
        PatternRule(Regex("\\blbs\\b|\\blandesbausparkasse\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_LBS),
        PatternRule(Regex("\\braisin\\b|\\bweltsparen\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_RAISIN),
        PatternRule(Regex("\\bdeutsche\\s*rentenversicherung\\b|\\bdrv\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DRV),
        PatternRule(Regex("\\bnaturstrom\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_NATURSTROM),
        PatternRule(Regex("\\bgreen\\s*planet\\s*energy\\b|\\bgreenpeace\\s*energy\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_GREEN_PLANET_ENERGY),
        PatternRule(Regex("\\byello(?:\\s*strom)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_YELLO),
        PatternRule(Regex("\\beprimo\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_EPRIMO),
        PatternRule(Regex("\\btibber\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TIBBER),
        PatternRule(Regex("\\boctopus\\s*energy\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_OCTOPUS_ENERGY),
        PatternRule(Regex("\\bmontana\\s*energie\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MONTANA_ENERGIE),
        PatternRule(Regex("\\bmaingau\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_MAINGAU),
        PatternRule(Regex("\\bgaedeke\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_GAEDEKE),
        PatternRule(Regex("\\bvonovia\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_VONOVIA),
        PatternRule(Regex("\\bleg\\s*(?:immobilien|wohnen)\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_LEG_IMMOBILIEN),
        PatternRule(Regex("\\btag\\s*(?:immobilien|wohnen)\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TAG_IMMOBILIEN),
        PatternRule(Regex("\\bdeutsche\\s*wohnen\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DEUTSCHE_WOHNEN),
        PatternRule(Regex("\\bwga\\s*dresden\\b|\\baufbau\\s*dresden\\b|\\bwga\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_WGA_DRESDEN),
        PatternRule(Regex("\\bwgj\\b|\\bwohnungsgenossenschaft\\s*johannstadt\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_WGJ_DRESDEN),
        PatternRule(Regex("\\bwgs\\b|\\bgl[uü]ckauf\\s*s[uü]d\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_WGS_DRESDEN),
        PatternRule(Regex("\\bewg\\s*dresden\\b|\\beisenbahner[-\\s]*wohnungsbau\\b|\\bewg\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_EWG_DRESDEN),
        PatternRule(Regex("\\bwid\\s*(?:dresden|wohnen)\\b|\\bwohnen\\s*in\\s*dresden\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_WID_DRESDEN),
        PatternRule(Regex("\\bimmoscout\\s*24\\b|\\bimmobilienscout\\s*24\\b|\\bimmoscout\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_IMMOSCOUT24),
        PatternRule(Regex("\\bimmowelt\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_IMMOWELT),
        PatternRule(Regex("\\bwg[-\\s]?gesucht\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_WG_GESUCHT),
        PatternRule(Regex("\\bista\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ISTA),
        PatternRule(Regex("\\btechem\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_TECHEM),
        PatternRule(Regex("\\bbrunata\\b|\\bmetrona\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BRUNATA_METRONA),
        PatternRule(Regex("\\bdomcura\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DOMCURA),
        PatternRule(Regex("\\bdevk\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DEVK),
        PatternRule(Regex("\\bsignal\\s*iduna\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SIGNAL_IDUNA),
        PatternRule(Regex("\\bgothaer\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_GOTHAER),
        PatternRule(Regex("\\bprovinzial\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_PROVINZIAL),
        PatternRule(Regex("\\bsparkassen[-\\s]*versicherung\\b|\\bsv\\s*sachsen\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_SV_SACHSEN),
        PatternRule(Regex("\\bcosmos\\s*direkt\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_COSMOSDIREKT),
        PatternRule(Regex("\\bda\\s*direkt\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_DA_DIREKT),
        PatternRule(Regex("\\bgetsafe\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_GETSAFE),
        PatternRule(Regex("\\bclark\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_CLARK),
        PatternRule(Regex("\\bikk(?:\\s*classic)?\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_IKK_CLASSIC),
        PatternRule(Regex("\\bbeitragsservice\\b|\\brundfunkbeitrag\\b|\\bgez\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BEITRAGSSERVICE),
        PatternRule(Regex("\\belster\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ELSTER),
        PatternRule(Regex("\\bbundesagentur\\s*f[uü]r\\s*arbeit\\b|\\barbeitsagentur\\b|\\barbeitsamt\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ARBEITSAGENTUR),
        PatternRule(Regex("\\bjobcenter\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_JOBCENTER),
        PatternRule(Regex("\\bfamilienkasse\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_FAMILIENKASSE),
        PatternRule(Regex("\\bzoll(?:amt|verwaltung)?\\b|\\bbundeszoll\\w*\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_ZOLL),
        PatternRule(Regex("\\bkraftfahrt[-\\s]*bundesamt\\b|\\bkba\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_KBA),
        PatternRule(Regex("\\bbamf\\b|\\bbundesamt\\s*f[uü]r\\s*migration\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_BAMF),
        PatternRule(Regex("\\bihk\\b|\\bhwk\\b|\\bhandelskammer\\b|\\bhandwerkskammer\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_IHK_HWK),
        PatternRule(Regex("\\bstadtreinigung\\b|\\babfallwirtschaft\\b|\\bm[uü]llabfuhr\\b|\\bm[uü]llgeb[uü]hr\\w*\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_STADTREINIGUNG),
        PatternRule(Regex("\\bstadtentw[aä]sserung\\b", RegexOption.IGNORE_CASE), TransactionIconType.BRAND_STADTENTWAESSERUNG)
    )

    private val topicRules: List<PatternRule> = listOf(
        PatternRule(
            Regex("\\b(tiere?|katze\\w*|kater|haustier\\w*|tierarzt|tierfutter|katzenstreu|katzenfutter|hunde?\\w*|futter|streu|zooplus|aquarium|vogel\\w*)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_CAT_PETS
        ),
        PatternRule(
            Regex("\\b(tanken|tankstelle\\w*|sprit|benzin|diesel|super\\s*e(?:10|5)|kraftstoff|esso|totalenergies|jet\\s+tankstelle|omv|orlen|avia|hem)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_FUEL
        ),
        PatternRule(
            Regex("\\b(auto\\w*|kfz\\w*|werkstatt|t[uü]v|parken|parkhaus|parkgeb[uü]hr\\w*|waschanlage|reifen|autow[aä]sche|blitzer|fahrzeug\\w*)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_CAR
        ),
        PatternRule(
            Regex("\\b(miete\\w*|wohnen|wohnung\\w*|hausgeld|nebenkosten|kaution|m[oö]bel\\w*|einrichtung\\w*|grundsteuer|hausrat)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_HOME_RENT
        ),
        PatternRule(
            Regex("\\b(strom\\w*|gas\\b|heizung\\w*|energie\\w*|stadtwerke|fernw[aä]rme|elektrizit[aä]t)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_UTILITIES_POWER
        ),
        PatternRule(
            Regex("\\b(wasser\\w*|abwasser\\w*)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_WATER
        ),
        PatternRule(
            Regex("\\b(internet|wlan|dsl|glasfaser|handy\\w*|telefon\\w*|mobilfunk|telekom|vodafone|congstar|rundfunk\\w*|gez)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_INTERNET_PHONE
        ),
        PatternRule(
            Regex("\\b(abo\\w*|netflix|spotify|disney\\+?|prime\\s*video|youtube|icloud|streaming|zeitschrift\\w*|zeitung\\w*)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_SUBSCRIPTIONS
        ),
        PatternRule(
            Regex("\\b(gehalt|lohn|rente|pension|einkommen|kindergeld|bonus|pr[aä]mie|urlaubsgeld|weihnachtsgeld|erstattung\\w*|r[uü]ckzahlung\\w*|dividende\\w*|zinsen|honorar|trinkgeld)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_SALARY_INCOME
        ),
        PatternRule(
            Regex("\\b(b[aä]cker\\w*|br[oö]tchen|kaffee\\w*|caf[eé]|kuchen|backwerk|kamps|eisdiele|konditorei)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_BAKERY_CAFE
        ),
        PatternRule(
            Regex("\\b(essen|restaurant\\w*|imbiss|pizza|pizzeria|d[oö]ner|sushi|burger|kantine|mittagessen|abendessen|fr[uü]hst[uü]ck|gastronomie|kneipe|lokal)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_RESTAURANT
        ),
        PatternRule(
            Regex("\\b(arzt|zahnarzt|gesundheit\\w*|medizin\\w*|medikament\\w*|krankenhaus|klinik|physio\\w*|optiker|brille\\w*|krankenkasse|therapie|massage|rezept)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_HEALTH
        ),
        PatternRule(
            Regex("\\b(kleidung|klamotten|schuhe?|mode|jacke|hose|pullover|t-?shirt|w[aä]sche|anzug|kleid)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_CLOTHING
        ),
        PatternRule(
            Regex("\\b(urlaub\\w*|reise\\w*|hotel\\w*|flug\\w*|fliegen|bahn|zug|deutschlandticket|bus\\b|stra[sß]enbahn|taxi|uber|fahrkarte\\w*|ticket\\w*|ferien\\w*|camping)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_TRAVEL_TRANSIT
        ),
        PatternRule(
            Regex("\\b(geschenk\\w*|geburtstag\\w*|weihnacht\\w*|ostern|hochzeit\\w*|blumen\\w*|florist\\w*|spende\\w*)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_GIFT
        ),
        PatternRule(
            Regex("\\b(versicherung\\w*|haftpflicht|steuer\\w*|finanzamt|bank\\w*|kontof[uü]hrung|geb[uü]hr\\w*|kredit\\w*|darlehen|rate\\b|beitrag|mitgliedsbeitrag)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_INSURANCE_FINANCE
        ),
        PatternRule(
            Regex("\\b(post\\b|paket\\w*|porto|versand\\w*|briefmarke\\w*|dpd|gls|einschreiben)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_POST_SHIPPING
        ),
        PatternRule(
            Regex("\\b(friseur\\w*|fris[oö]r\\w*|kosmetik\\w*|beauty|nagelstudio|parf[uü]m\\w*|haarschnitt)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_BEAUTY_HAIR
        ),
        PatternRule(
            Regex("\\b(sport\\w*|fitness\\w*|gym|verein\\w*|schwimmbad|therme|sauna|fahrrad\\w*)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_FITNESS_SPORT
        ),
        PatternRule(
            Regex("\\b(freizeit\\w*|kino|konzert\\w*|theater|hobby\\w*|spiel\\w*|buch|b[uü]cher\\w*|ausflug|zoo\\b|museum|musik)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_LEISURE_HOBBY
        ),
        PatternRule(
            Regex("\\b(baumarkt|garten\\w*|werkzeug\\w*|renovier\\w*|pflanze\\w*|handwerk\\w*)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_DIY_GARDEN
        ),
        PatternRule(
            Regex("\\b(elektronik|technik|computer|laptop|pc\\b|fernseher|drucker|kabel|zubeh[oö]r|kopfh[oö]rer)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_ELECTRONICS
        ),
        PatternRule(
            Regex("\\b(kind\\b|kinder\\w*|schule\\w*|kita|kindergarten|spielzeug\\w*|taschengeld|nachhilfe|schulbuch)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_KIDS_SCHOOL
        ),
        PatternRule(
            Regex("\\b(bargeld\\w*|abhebung\\w*|einzahlung\\w*|umbuchung\\w*|briefumschlag|umschlag|sparen|r[uü]cklage\\w*|sparkonto|tagesgeld|etf|aktie\\w*|depot)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_CASH_TRANSFER
        ),
        PatternRule(
            Regex("\\b(einkauf\\w*|einkaufen|supermarkt|lebensmittel|drogerie|getr[aä]nke\\w*|wocheneinkauf|haushalt\\w*|shopping|markt)\\b", RegexOption.IGNORE_CASE),
            TransactionIconType.TOPIC_GROCERIES
        )
    )

    fun resolveVisual(
        zweck: String?,
        notiz: String?,
        isExpense: Boolean = true,
        customRules: List<CustomTransactionIconRule> = emptyList()
    ): ResolvedTransactionIcon {
        val cleanZweck = zweck?.substringBefore(':')?.trim().orEmpty()
        val cleanNotiz = notiz?.trim().orEmpty()

        val matchedCustom = findMatchingCustomRule(cleanZweck, cleanNotiz, customRules)
        if (matchedCustom != null) {
            return ResolvedTransactionIcon(
                iconKey = matchedCustom.iconKey,
                customColorHex = matchedCustom.colorHex
            )
        }

        val defaultType = resolve(zweck = zweck, notiz = notiz, isExpense = isExpense)
        return ResolvedTransactionIcon(iconKey = defaultType.key, customColorHex = null)
    }

    fun findMatchingCustomRule(
        cleanZweck: String,
        cleanNotiz: String,
        customRules: List<CustomTransactionIconRule>
    ): CustomTransactionIconRule? {
        if (customRules.isEmpty()) return null
        val lowerZweck = cleanZweck.lowercase(Locale.GERMAN)
        val lowerNotiz = cleanNotiz.lowercase(Locale.GERMAN)

        if (lowerZweck.isNotEmpty()) {
            val exactZweck = customRules.firstOrNull { rule ->
                rule.target != IconRuleTarget.NOTIZ_ONLY &&
                    rule.keywordsList.any { it.lowercase(Locale.GERMAN) == lowerZweck }
            }
            if (exactZweck != null) return exactZweck
        }

        var bestRule: CustomTransactionIconRule? = null
        var bestMatchLen = 0
        for (rule in customRules) {
            for (rawKw in rule.keywordsList) {
                val kw = rawKw.lowercase(Locale.GERMAN)
                if (kw.isEmpty()) continue
                val matches = when (rule.target) {
                    IconRuleTarget.ZWECK_ONLY -> lowerZweck.contains(kw)
                    IconRuleTarget.NOTIZ_ONLY -> lowerNotiz.contains(kw)
                    IconRuleTarget.BOTH -> lowerZweck.contains(kw) || lowerNotiz.contains(kw)
                }
                if (matches && kw.length > bestMatchLen) {
                    bestMatchLen = kw.length
                    bestRule = rule
                }
            }
        }
        return bestRule
    }

    private const val MAX_CACHE_ENTRIES = 2048
    private val resolveCache = ConcurrentHashMap<String, TransactionIconType>()

    /**
     * Automatisch aus [brandRules] abgeleiteter 2-Zeichen-Bigram-Index:
     * Reduziert die Anzahl geprüfter Regexes pro ungesehener Buchung von 320+ auf meist 0–3,
     * ohne irgendeinen Regex-Treffer zu verlieren (exakte Prioritätsreihenfolge bleibt erhalten).
     */
    private class BrandFastIndex(rules: List<PatternRule>) {
        val buckets: Map<Int, IntArray>
        val fallbackIndices: IntArray

        init {
            val tmpBuckets = HashMap<Int, MutableList<Int>>(512)
            val tmpFallback = mutableListOf<Int>()
            for (idx in rules.indices) {
                val branchLiterals = extractMandatoryLiteralsPerBranch(rules[idx].regex.pattern)
                if (branchLiterals != null) {
                    val seenBigrams = HashSet<Int>()
                    for (lit in branchLiterals) {
                        val key = bigramKey(lit[0], lit[1])
                        if (seenBigrams.add(key)) {
                            tmpBuckets.getOrPut(key) { mutableListOf() }.add(idx)
                        }
                    }
                } else {
                    tmpFallback.add(idx)
                }
            }
            buckets = tmpBuckets.mapValues { it.value.toIntArray() }
            fallbackIndices = tmpFallback.toIntArray()
        }

        companion object {
            fun bigramKey(c0: Char, c1: Char): Int = (c0.code shl 16) or c1.code

            /**
             * Teilt ein Regex-Muster an obersten `|`-Alternativen und sucht für jede Alternative
             * einen garantiert vorkommenden 2+-Zeichen-Literal-Abschnitt außerhalb von optionalen
             * Gruppen/Zeichenklassen. Gelingt dies nicht für alle Alternativen, liefert sie null
             * (Regel landet sicher in [fallbackIndices]).
             */
            private fun extractMandatoryLiteralsPerBranch(pattern: String): List<String>? {
                val branches = splitTopLevelAlternations(pattern)
                val result = ArrayList<String>(branches.size)
                for (branch in branches) {
                    val lit = findMandatoryLiteral(branch) ?: return null
                    result.add(lit)
                }
                return result
            }

            private fun splitTopLevelAlternations(pattern: String): List<String> {
                val parts = mutableListOf<String>()
                var depthParen = 0
                var inBracket = false
                var escaped = false
                var start = 0
                for (i in pattern.indices) {
                    val ch = pattern[i]
                    if (escaped) {
                        escaped = false
                        continue
                    }
                    when (ch) {
                        '\\' -> escaped = true
                        '[' -> if (!inBracket) inBracket = true
                        ']' -> if (inBracket) inBracket = false
                        '(' -> if (!inBracket) depthParen++
                        ')' -> if (!inBracket && depthParen > 0) depthParen--
                        '|' -> if (!inBracket && depthParen == 0) {
                            parts.add(pattern.substring(start, i))
                            start = i + 1
                        }
                    }
                }
                parts.add(pattern.substring(start))
                return parts
            }

            private fun findMandatoryLiteral(branch: String): String? {
                var depthParen = 0
                var inBracket = false
                var best = ""
                val current = StringBuilder()
                var i = 0
                while (i < branch.length) {
                    val ch = branch[i]
                    if (ch == '\\') {
                        // Escape-Sequenz wie \b, \s, \., \+ -> aktuelles Literal ggf. beenden
                        if (i + 1 < branch.length && branch[i + 1] == '.') {
                            val nextAfter = branch.getOrNull(i + 2)
                            if (depthParen == 0 && !inBracket && nextAfter != '?' && nextAfter != '*') {
                                current.append('.')
                            } else {
                                if (current.length > best.length) best = current.toString()
                                current.setLength(0)
                            }
                        } else {
                            if (current.length > best.length) best = current.toString()
                            current.setLength(0)
                        }
                        i += 2
                        continue
                    }
                    when (ch) {
                        '[' -> {
                            if (current.length > best.length) best = current.toString()
                            current.setLength(0)
                            inBracket = true
                        }
                        ']' -> inBracket = false
                        '(' -> {
                            if (current.length > best.length) best = current.toString()
                            current.setLength(0)
                            if (!inBracket) depthParen++
                        }
                        ')' -> {
                            if (current.length > best.length) best = current.toString()
                            current.setLength(0)
                            if (!inBracket && depthParen > 0) depthParen--
                        }
                        else -> {
                            if (depthParen == 0 && !inBracket && (ch in 'a'..'z' || ch in '0'..'9')) {
                                val nextCh = branch.getOrNull(i + 1)
                                if (nextCh == '?' || nextCh == '*' || nextCh == '{') {
                                    if (current.length > best.length) best = current.toString()
                                    current.setLength(0)
                                } else {
                                    current.append(ch)
                                }
                            } else {
                                if (current.length > best.length) best = current.toString()
                                current.setLength(0)
                            }
                        }
                    }
                    i++
                }
                if (current.length > best.length) best = current.toString()
                return if (best.length >= 2) best else null
            }
        }
    }

    private val brandFastIndex: BrandFastIndex by lazy { BrandFastIndex(brandRules) }

    fun resolve(
        zweck: String?,
        notiz: String?,
        isExpense: Boolean = true
    ): TransactionIconType {
        val cleanZweck = zweck?.substringBefore(':')?.trim().orEmpty()
        val cleanNotiz = notiz?.trim().orEmpty()
        val cacheKey = "$cleanZweck\u0000$cleanNotiz\u0000${if (isExpense) '1' else '0'}"
        resolveCache[cacheKey]?.let { return it }

        val computed = resolveUncached(cleanZweck, cleanNotiz, isExpense)
        if (resolveCache.size >= MAX_CACHE_ENTRIES) {
            resolveCache.clear()
        }
        resolveCache[cacheKey] = computed
        return computed
    }

    private fun resolveUncached(
        cleanZweck: String,
        cleanNotiz: String,
        isExpense: Boolean
    ): TransactionIconType {
        val zweckBrand = matchBrand(cleanZweck)
        if (zweckBrand != null) return zweckBrand

        val zweckTopic = matchTopic(cleanZweck)

        val noteBrand = matchBrand(cleanNotiz)
        if (noteBrand != null) {
            if (shouldNoteBrandOverrideZweckTopic(zweckTopic, noteBrand.brandDomain)) {
                return noteBrand
            }
        }

        if (zweckTopic != null) return zweckTopic

        val noteTopic = matchTopic(cleanNotiz)
        if (noteTopic != null) return noteTopic

        return if (isExpense) TransactionIconType.FALLBACK_EXPENSE else TransactionIconType.FALLBACK_INCOME
    }

    private fun shouldNoteBrandOverrideZweckTopic(
        zweckTopic: TransactionIconType?,
        domain: TransactionBrandDomain?
    ): Boolean {
        if (domain == null) return false
        if (zweckTopic == null) return true
        if (zweckTopic == TransactionIconType.TOPIC_GROCERIES) return true

        return when (zweckTopic) {
            TransactionIconType.TOPIC_FUEL -> domain == TransactionBrandDomain.FUEL || domain == TransactionBrandDomain.TRAVEL_MOBILITY
            TransactionIconType.TOPIC_CAR -> domain == TransactionBrandDomain.FUEL || domain == TransactionBrandDomain.TRAVEL_MOBILITY
            TransactionIconType.TOPIC_TRAVEL_TRANSIT -> domain == TransactionBrandDomain.TRAVEL_MOBILITY
            TransactionIconType.TOPIC_CAT_PETS -> domain == TransactionBrandDomain.PET
            TransactionIconType.TOPIC_POST_SHIPPING -> domain == TransactionBrandDomain.POST
            TransactionIconType.TOPIC_HEALTH -> domain == TransactionBrandDomain.HEALTH || domain == TransactionBrandDomain.INSURANCE || domain == TransactionBrandDomain.COSMETICS
            TransactionIconType.TOPIC_BEAUTY_HAIR -> domain == TransactionBrandDomain.COSMETICS || domain == TransactionBrandDomain.GENERAL_RETAIL
            TransactionIconType.TOPIC_RESTAURANT, TransactionIconType.TOPIC_BAKERY_CAFE -> domain == TransactionBrandDomain.FOOD
            TransactionIconType.TOPIC_INSURANCE_FINANCE -> domain == TransactionBrandDomain.FINANCE || domain == TransactionBrandDomain.INSURANCE || domain == TransactionBrandDomain.AUTHORITY
            TransactionIconType.TOPIC_SALARY_INCOME -> domain == TransactionBrandDomain.AUTHORITY || domain == TransactionBrandDomain.FINANCE
            TransactionIconType.TOPIC_CASH_TRANSFER -> domain == TransactionBrandDomain.FINANCE
            TransactionIconType.TOPIC_UTILITIES_POWER, TransactionIconType.TOPIC_WATER -> domain == TransactionBrandDomain.ENERGY || domain == TransactionBrandDomain.AUTHORITY
            TransactionIconType.TOPIC_INTERNET_PHONE -> domain == TransactionBrandDomain.TELECOM || domain == TransactionBrandDomain.AUTHORITY
            TransactionIconType.TOPIC_SUBSCRIPTIONS -> domain == TransactionBrandDomain.STREAMING || domain == TransactionBrandDomain.TELECOM || domain == TransactionBrandDomain.ELECTRONICS
            TransactionIconType.TOPIC_DIY_GARDEN -> domain == TransactionBrandDomain.DIY
            TransactionIconType.TOPIC_HOME_RENT -> domain == TransactionBrandDomain.FURNITURE || domain == TransactionBrandDomain.DIY || domain == TransactionBrandDomain.ENERGY || domain == TransactionBrandDomain.AUTHORITY
            TransactionIconType.TOPIC_ELECTRONICS -> domain == TransactionBrandDomain.ELECTRONICS
            TransactionIconType.TOPIC_CLOTHING -> domain == TransactionBrandDomain.FASHION || domain == TransactionBrandDomain.SPORT
            TransactionIconType.TOPIC_FITNESS_SPORT -> domain == TransactionBrandDomain.SPORT
            TransactionIconType.TOPIC_LEISURE_HOBBY, TransactionIconType.TOPIC_KIDS_SCHOOL -> domain == TransactionBrandDomain.BOOKS_MEDIA || domain == TransactionBrandDomain.STREAMING || domain == TransactionBrandDomain.ELECTRONICS
            TransactionIconType.TOPIC_GIFT -> domain == TransactionBrandDomain.FASHION || domain == TransactionBrandDomain.BOOKS_MEDIA || domain == TransactionBrandDomain.GENERAL_RETAIL || domain == TransactionBrandDomain.COSMETICS
            else -> false
        }
    }

    private fun matchBrand(text: String): TransactionIconType? {
        if (text.length < 2) return null
        val lower = text.lowercase(Locale.GERMAN)
        val index = brandFastIndex
        var bestRuleIdx = Int.MAX_VALUE

        // 1. Kandidaten über 2-Zeichen-Bigramme aus dem Text prüfen (meist nur 0–3 Regexes statt 320+)
        val buckets = index.buckets
        for (i in 0 until lower.length - 1) {
            val c0 = lower[i]
            val c1 = lower[i + 1]
            if (c0 == ' ' || c1 == ' ') continue
            val candidateIndices = buckets[BrandFastIndex.bigramKey(c0, c1)] ?: continue
            for (ruleIdx in candidateIndices) {
                if (ruleIdx >= bestRuleIdx) break
                if (brandRules[ruleIdx].regex.containsMatchIn(lower)) {
                    bestRuleIdx = ruleIdx
                    break
                }
            }
        }

        // 2. Wenige komplexe Sonder-Regeln (ohne festes 2-Zeichen-Literal) prüfen
        for (ruleIdx in index.fallbackIndices) {
            if (ruleIdx >= bestRuleIdx) break
            if (brandRules[ruleIdx].regex.containsMatchIn(lower)) {
                bestRuleIdx = ruleIdx
                break
            }
        }

        return if (bestRuleIdx != Int.MAX_VALUE) brandRules[bestRuleIdx].icon else null
    }

    private fun matchTopic(text: String): TransactionIconType? {
        if (text.isBlank()) return null
        val lower = text.lowercase(Locale.GERMAN)
        return topicRules.firstOrNull { it.regex.containsMatchIn(lower) }?.icon
    }
}
