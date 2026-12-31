package com.example.easylife.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.easylife.R
import com.example.easylife.data.util.CustomIconStorage
import com.example.easylife.data.util.CustomTransactionIconRule
import com.example.easylife.data.util.TransactionIconResolver
import com.example.easylife.data.util.TransactionIconRuleState
import com.example.easylife.data.util.TransactionIconType

/**
 * 100 % offline gerendertes Transaktions-Icon (originalgetreue deutsche Marken-Logos als
 * eingebettete WebP-Ressourcen oder über 180 Vektor-Icons), automatisch passend zu Zweck,
 * Notiz sowie den benutzerdefinierten Icon-Regeln.
 */
@Composable
fun TransactionIconBadge(
    zweck: String?,
    notiz: String?,
    isExpense: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    customRules: List<CustomTransactionIconRule>? = null
) {
    val activeRules = customRules ?: TransactionIconRuleState.rules.collectAsState().value
    val resolved = remember(zweck, notiz, isExpense, activeRules) {
        TransactionIconResolver.resolveVisual(
            zweck = zweck,
            notiz = notiz,
            isExpense = isExpense,
            customRules = activeRules
        )
    }
    TransactionIconBadgeByKey(
        iconKey = resolved.iconKey,
        customColorHex = resolved.customColorHex,
        modifier = modifier,
        size = size
    )
}

/**
 * Rendert ein beliebiges Icon aus [TransactionIconCatalog] per Key inkl. optionaler Wunschfarbe.
 * Nutzt einen direkten Fast-Path für alle 320 Marken-Logos und Standard-Themen, ohne beim
 * Seitenwechsel den kompletten 420+-Icon-Katalog auf dem Main-Thread initialisieren zu müssen.
 */
@Composable
fun TransactionIconBadgeByKey(
    iconKey: String,
    customColorHex: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val cornerRadius = (size.value * 0.27f).dp
    val shape = RoundedCornerShape(cornerRadius)
    val customColor = remember(customColorHex) { TransactionIconCatalog.parseColorOrNull(customColorHex) }

    // Fast-Path 0: Vom Nutzer lokal gespeichertes eigenes Bild-Icon (128×128 WebP aus Galerie / Web-Suche)
    if (CustomIconStorage.isCustomIconKey(iconKey)) {
        val context = LocalContext.current
        val storageVersion by CustomIconStorage.version.collectAsState()
        val customBitmap = remember(iconKey, storageVersion) {
            CustomIconStorage.ensureInitialized(context)
            CustomIconStorage.getImageBitmap(context, iconKey)
        }
        if (customBitmap != null) {
            CustomBitmapLogoBadge(
                bitmap = customBitmap,
                contentDescription = CustomIconStorage.findMetaByKey(iconKey)?.label ?: "Eigenes Icon",
                customColor = customColor,
                size = size,
                shape = shape,
                modifier = modifier
            )
            return
        }
    }

    // Fast-Path 1: Direktes Marken-Logo oder Katzen-Icon ohne allIcons-Initialisierung
    val directType = remember(iconKey) { TransactionIconType.byKey(iconKey) }
    if (directType != null) {
        if (directType == TransactionIconType.TOPIC_CAT_PETS) {
            CatTopicBadge(
                tint = customColor ?: Color(0xFFE65100),
                size = size,
                shape = shape,
                modifier = modifier
            )
            return
        }
        val brandRes = brandDrawableRes(directType)
        if (brandRes != null) {
            BrandLogoDrawableBadge(
                resId = brandRes,
                contentDescription = directType.key,
                customColor = customColor,
                size = size,
                shape = shape,
                modifier = modifier
            )
            return
        }
    }

    // Fast-Path 2: Eingebaute Standard-Themen-Vektoren direkt auflösen (nur benötigtes Icon laden)
    val fastTopic = fastDefaultVectorSpec(iconKey)
    if (fastTopic != null) {
        VectorTopicBadge(
            icon = fastTopic.first,
            tint = customColor ?: fastTopic.second,
            size = size,
            shape = shape,
            modifier = modifier
        )
        return
    }

    // Fallback: Benutzerdefiniertes Icon aus dem kompletten Icon-Katalog
    val entry = remember(iconKey) { TransactionIconCatalog.findByKey(iconKey) }
    val vector = entry?.vector ?: Icons.AutoMirrored.Filled.ReceiptLong
    val tint = customColor
        ?: TransactionIconCatalog.parseColorOrNull(entry?.defaultColorHex)
        ?: MaterialTheme.colorScheme.primary

    VectorTopicBadge(
        icon = vector,
        tint = tint,
        size = size,
        shape = shape,
        modifier = modifier
    )
}

private fun fastDefaultVectorSpec(iconKey: String): Pair<ImageVector, Color>? = when (iconKey) {
    "mat_shopping_cart" -> Icons.Default.ShoppingCart to Color(0xFF2E7D32)
    "mat_local_gas_station" -> Icons.Default.LocalGasStation to Color(0xFFD84315)
    "mat_directions_car" -> Icons.Default.DirectionsCar to Color(0xFF37474F)
    "mat_home" -> Icons.Default.Home to Color(0xFF3949AB)
    "mat_bolt" -> Icons.Default.Bolt to Color(0xFFF9A825)
    "mat_water_drop" -> Icons.Default.WaterDrop to Color(0xFF0288D1)
    "mat_wifi" -> Icons.Default.Wifi to Color(0xFF00838F)
    "mat_subscriptions" -> Icons.Default.Subscriptions to Color(0xFF7B1FA2)
    "mat_account_balance_wallet" -> Icons.Default.AccountBalanceWallet to Color(0xFF1B5E20)
    "mat_bakery_dining" -> Icons.Default.BakeryDining to Color(0xFF8D6E63)
    "mat_restaurant" -> Icons.Default.Restaurant to Color(0xFFD84315)
    "mat_local_hospital" -> Icons.Default.LocalHospital to Color(0xFFD32F2F)
    "mat_checkroom" -> Icons.Default.Checkroom to Color(0xFFAD1457)
    "mat_flight" -> Icons.Default.Flight to Color(0xFF0277BD)
    "mat_card_giftcard" -> Icons.Default.CardGiftcard to Color(0xFFD81B60)
    "mat_account_balance" -> Icons.Default.AccountBalance to Color(0xFF1565C0)
    "mat_local_shipping" -> Icons.Default.LocalShipping to Color(0xFFF57F17)
    "mat_content_cut" -> Icons.Default.ContentCut to Color(0xFFC2185B)
    "mat_fitness_center" -> Icons.Default.FitnessCenter to Color(0xFF00796B)
    "mat_confirmation_number" -> Icons.Default.ConfirmationNumber to Color(0xFF5E35B1)
    "mat_handyman" -> Icons.Default.Handyman to Color(0xFF558B2F)
    "mat_devices" -> Icons.Default.Devices to Color(0xFF455A64)
    "mat_child_care" -> Icons.Default.ChildCare to Color(0xFF00838F)
    "mat_savings" -> Icons.Default.Savings to Color(0xFF00695C)
    "mat_trending_up" -> Icons.AutoMirrored.Filled.TrendingUp to Color(0xFF2E7D32)
    "mat_receipt_long" -> Icons.AutoMirrored.Filled.ReceiptLong to Color(0xFF455A64)
    else -> null
}

/**
 * Ordnet jedem Marken-[TransactionIconType] seine lokal in `res/drawable-nodpi/` verpackte,
 * 100 % offline verfügbare Original-Logo-Ressource zu.
 */
@DrawableRes
internal fun brandDrawableRes(type: TransactionIconType): Int? = when (type) {
    // Supermärkte & Discounter
    TransactionIconType.BRAND_KAUFLAND -> R.drawable.ic_brand_kaufland
    TransactionIconType.BRAND_REWE -> R.drawable.ic_brand_rewe
    TransactionIconType.BRAND_LIDL -> R.drawable.ic_brand_lidl
    TransactionIconType.BRAND_ALDI -> R.drawable.ic_brand_aldi
    TransactionIconType.BRAND_EDEKA -> R.drawable.ic_brand_edeka
    TransactionIconType.BRAND_NETTO -> R.drawable.ic_brand_netto
    TransactionIconType.BRAND_PENNY -> R.drawable.ic_brand_penny
    TransactionIconType.BRAND_NORMA -> R.drawable.ic_brand_norma
    TransactionIconType.BRAND_GLOBUS -> R.drawable.ic_brand_globus
    TransactionIconType.BRAND_ALNATURA -> R.drawable.ic_brand_alnatura
    TransactionIconType.BRAND_MARKTKAUF -> R.drawable.ic_brand_marktkauf
    TransactionIconType.BRAND_TEGUT -> R.drawable.ic_brand_tegut

    // Drogerien, Parfümerie & Optik
    TransactionIconType.BRAND_DM -> R.drawable.ic_brand_dm
    TransactionIconType.BRAND_ROSSMANN -> R.drawable.ic_brand_rossmann
    TransactionIconType.BRAND_MUELLER -> R.drawable.ic_brand_mueller
    TransactionIconType.BRAND_BUDNI -> R.drawable.ic_brand_budni
    TransactionIconType.BRAND_DOUGLAS -> R.drawable.ic_brand_douglas
    TransactionIconType.BRAND_FIELMANN -> R.drawable.ic_brand_fielmann

    // Elektronik & Technik
    TransactionIconType.BRAND_MEDIAMARKT -> R.drawable.ic_brand_mediamarkt
    TransactionIconType.BRAND_SATURN -> R.drawable.ic_brand_saturn
    TransactionIconType.BRAND_EXPERT -> R.drawable.ic_brand_expert
    TransactionIconType.BRAND_EURONICS -> R.drawable.ic_brand_euronics

    // Mode, Schuhe, Schmuck & Sport
    TransactionIconType.BRAND_HM -> R.drawable.ic_brand_hm
    TransactionIconType.BRAND_CA -> R.drawable.ic_brand_ca
    TransactionIconType.BRAND_PEEK_CLOPPENBURG -> R.drawable.ic_brand_peek_cloppenburg
    TransactionIconType.BRAND_ZALANDO -> R.drawable.ic_brand_zalando
    TransactionIconType.BRAND_ABOUT_YOU -> R.drawable.ic_brand_about_you
    TransactionIconType.BRAND_DEICHMANN -> R.drawable.ic_brand_deichmann
    TransactionIconType.BRAND_ZARA -> R.drawable.ic_brand_zara
    TransactionIconType.BRAND_MANGO -> R.drawable.ic_brand_mango
    TransactionIconType.BRAND_NEW_YORKER -> R.drawable.ic_brand_new_yorker
    TransactionIconType.BRAND_TAKKO -> R.drawable.ic_brand_takko
    TransactionIconType.BRAND_ERNSTINGS -> R.drawable.ic_brand_ernstings
    TransactionIconType.BRAND_KIK -> R.drawable.ic_brand_kik
    TransactionIconType.BRAND_FOOT_LOCKER -> R.drawable.ic_brand_foot_locker
    TransactionIconType.BRAND_JD_SPORTS -> R.drawable.ic_brand_jd_sports
    TransactionIconType.BRAND_ADIDAS -> R.drawable.ic_brand_adidas
    TransactionIconType.BRAND_DECATHLON -> R.drawable.ic_brand_decathlon
    TransactionIconType.BRAND_CHRIST -> R.drawable.ic_brand_christ

    // Möbel, Baumarkt & Non-Food
    TransactionIconType.BRAND_IKEA -> R.drawable.ic_brand_ikea
    TransactionIconType.BRAND_HOEFFNER -> R.drawable.ic_brand_hoeffner
    TransactionIconType.BRAND_XXXLUTZ -> R.drawable.ic_brand_xxxlutz
    TransactionIconType.BRAND_POCO -> R.drawable.ic_brand_poco
    TransactionIconType.BRAND_ROLLER -> R.drawable.ic_brand_roller
    TransactionIconType.BRAND_BAUHAUS -> R.drawable.ic_brand_bauhaus
    TransactionIconType.BRAND_OBI -> R.drawable.ic_brand_obi
    TransactionIconType.BRAND_HORNBACH -> R.drawable.ic_brand_hornbach
    TransactionIconType.BRAND_TOOM -> R.drawable.ic_brand_toom
    TransactionIconType.BRAND_HAGEBAU -> R.drawable.ic_brand_hagebau
    TransactionIconType.BRAND_ACTION -> R.drawable.ic_brand_action
    TransactionIconType.BRAND_TEDI -> R.drawable.ic_brand_tedi
    TransactionIconType.BRAND_NANU_NANA -> R.drawable.ic_brand_nanu_nana
    TransactionIconType.BRAND_WOOLWORTH -> R.drawable.ic_brand_woolworth

    // Online, Buch, Warenhaus & Tierbedarf
    TransactionIconType.BRAND_AMAZON -> R.drawable.ic_brand_amazon
    TransactionIconType.BRAND_OTTO -> R.drawable.ic_brand_otto
    TransactionIconType.BRAND_EBAY -> R.drawable.ic_brand_ebay
    TransactionIconType.BRAND_TCHIBO -> R.drawable.ic_brand_tchibo
    TransactionIconType.BRAND_THALIA -> R.drawable.ic_brand_thalia
    TransactionIconType.BRAND_HUGENDUBEL -> R.drawable.ic_brand_hugendubel
    TransactionIconType.BRAND_GALERIA -> R.drawable.ic_brand_galeria
    TransactionIconType.BRAND_FRESSNAPF -> R.drawable.ic_brand_fressnapf

    // Post, Tanken, Essen, Gesundheit & Finanzen
    TransactionIconType.BRAND_DEUTSCHE_POST -> R.drawable.ic_brand_deutsche_post
    TransactionIconType.BRAND_DHL -> R.drawable.ic_brand_dhl
    TransactionIconType.BRAND_HERMES -> R.drawable.ic_brand_hermes
    TransactionIconType.BRAND_ARAL -> R.drawable.ic_brand_aral
    TransactionIconType.BRAND_SHELL -> R.drawable.ic_brand_shell
    TransactionIconType.BRAND_MCDONALDS -> R.drawable.ic_brand_mcdonalds
    TransactionIconType.BRAND_BURGER_KING -> R.drawable.ic_brand_burger_king
    TransactionIconType.BRAND_LIEFERANDO -> R.drawable.ic_brand_lieferando
    TransactionIconType.BRAND_APOTHEKE -> R.drawable.ic_brand_apotheke
    TransactionIconType.BRAND_PAYPAL -> R.drawable.ic_brand_paypal
    TransactionIconType.BRAND_SPARKASSE -> R.drawable.ic_brand_sparkasse
    TransactionIconType.BRAND_VOLKSBANK -> R.drawable.ic_brand_volksbank

    // Erweiterte Alltagsmarken & Unternehmen (166)
    TransactionIconType.BRAND_PRIME_VIDEO -> R.drawable.ic_brand_prime_video
    TransactionIconType.BRAND_AMAZON_LOGISTICS -> R.drawable.ic_brand_amazon_logistics
    TransactionIconType.BRAND_APPLE_PAY -> R.drawable.ic_brand_apple_pay
    TransactionIconType.BRAND_APPLE_MUSIC -> R.drawable.ic_brand_apple_music
    TransactionIconType.BRAND_APPLE_TV -> R.drawable.ic_brand_apple_tv
    TransactionIconType.BRAND_GOOGLE_PAY -> R.drawable.ic_brand_google_pay
    TransactionIconType.BRAND_UBER_EATS -> R.drawable.ic_brand_uber_eats
    TransactionIconType.BRAND_KLEINANZEIGEN -> R.drawable.ic_brand_kleinanzeigen
    TransactionIconType.BRAND_POSTBANK -> R.drawable.ic_brand_postbank
    TransactionIconType.BRAND_EON -> R.drawable.ic_brand_eon
    TransactionIconType.BRAND_ENBW -> R.drawable.ic_brand_enbw
    TransactionIconType.BRAND_JYSK -> R.drawable.ic_brand_jysk
    TransactionIconType.BRAND_LICHTBLICK -> R.drawable.ic_brand_lichtblick
    TransactionIconType.BRAND_RWE -> R.drawable.ic_brand_rwe
    TransactionIconType.BRAND_SACHSENENERGIE -> R.drawable.ic_brand_sachsenenergie
    TransactionIconType.BRAND_VATTENFALL -> R.drawable.ic_brand_vattenfall
    TransactionIconType.BRAND_AMERICAN_EXPRESS -> R.drawable.ic_brand_american_express
    TransactionIconType.BRAND_COMDIRECT -> R.drawable.ic_brand_comdirect
    TransactionIconType.BRAND_COMMERZBANK -> R.drawable.ic_brand_commerzbank
    TransactionIconType.BRAND_CONSORSBANK -> R.drawable.ic_brand_consorsbank
    TransactionIconType.BRAND_DEUTSCHE_BANK -> R.drawable.ic_brand_deutsche_bank
    TransactionIconType.BRAND_DKB -> R.drawable.ic_brand_dkb
    TransactionIconType.BRAND_ING -> R.drawable.ic_brand_ing
    TransactionIconType.BRAND_KLARNA -> R.drawable.ic_brand_klarna
    TransactionIconType.BRAND_MASTERCARD -> R.drawable.ic_brand_mastercard
    TransactionIconType.BRAND_N26 -> R.drawable.ic_brand_n26
    TransactionIconType.BRAND_REVOLUT -> R.drawable.ic_brand_revolut
    TransactionIconType.BRAND_SCALABLE_CAPITAL -> R.drawable.ic_brand_scalable_capital
    TransactionIconType.BRAND_TRADE_REPUBLIC -> R.drawable.ic_brand_trade_republic
    TransactionIconType.BRAND_VISA -> R.drawable.ic_brand_visa
    TransactionIconType.BRAND_COLGATE -> R.drawable.ic_brand_colgate
    TransactionIconType.BRAND_LOREAL -> R.drawable.ic_brand_loreal
    TransactionIconType.BRAND_NIVEA -> R.drawable.ic_brand_nivea
    TransactionIconType.BRAND_ORAL_B -> R.drawable.ic_brand_oral_b
    TransactionIconType.BRAND_PAMPERS -> R.drawable.ic_brand_pampers
    TransactionIconType.BRAND_PERSIL -> R.drawable.ic_brand_persil
    TransactionIconType.BRAND_RITUALS -> R.drawable.ic_brand_rituals
    TransactionIconType.BRAND_SCHWARZKOPF -> R.drawable.ic_brand_schwarzkopf
    TransactionIconType.BRAND_COCA_COLA -> R.drawable.ic_brand_coca_cola
    TransactionIconType.BRAND_DOMINOS -> R.drawable.ic_brand_dominos
    TransactionIconType.BRAND_DR_OETKER -> R.drawable.ic_brand_dr_oetker
    TransactionIconType.BRAND_FERRERO -> R.drawable.ic_brand_ferrero
    TransactionIconType.BRAND_HARIBO -> R.drawable.ic_brand_haribo
    TransactionIconType.BRAND_HELLOFRESH -> R.drawable.ic_brand_hellofresh
    TransactionIconType.BRAND_KFC -> R.drawable.ic_brand_kfc
    TransactionIconType.BRAND_MELITTA -> R.drawable.ic_brand_melitta
    TransactionIconType.BRAND_MILKA -> R.drawable.ic_brand_milka
    TransactionIconType.BRAND_NESTLE -> R.drawable.ic_brand_nestle
    TransactionIconType.BRAND_NORDSEE -> R.drawable.ic_brand_nordsee
    TransactionIconType.BRAND_PEPSICO -> R.drawable.ic_brand_pepsico
    TransactionIconType.BRAND_RED_BULL -> R.drawable.ic_brand_red_bull
    TransactionIconType.BRAND_RITTER_SPORT -> R.drawable.ic_brand_ritter_sport
    TransactionIconType.BRAND_STARBUCKS -> R.drawable.ic_brand_starbucks
    TransactionIconType.BRAND_SUBWAY -> R.drawable.ic_brand_subway
    TransactionIconType.BRAND_WOLT -> R.drawable.ic_brand_wolt
    TransactionIconType.BRAND_ADAC -> R.drawable.ic_brand_adac
    TransactionIconType.BRAND_AIRBNB -> R.drawable.ic_brand_airbnb
    TransactionIconType.BRAND_AUDI -> R.drawable.ic_brand_audi
    TransactionIconType.BRAND_BMW -> R.drawable.ic_brand_bmw
    TransactionIconType.BRAND_BOLT -> R.drawable.ic_brand_bolt
    TransactionIconType.BRAND_BOOKING -> R.drawable.ic_brand_booking
    TransactionIconType.BRAND_DEUTSCHE_BAHN -> R.drawable.ic_brand_deutsche_bahn
    TransactionIconType.BRAND_ESSO -> R.drawable.ic_brand_esso
    TransactionIconType.BRAND_EUROPCAR -> R.drawable.ic_brand_europcar
    TransactionIconType.BRAND_EUROWINGS -> R.drawable.ic_brand_eurowings
    TransactionIconType.BRAND_FLIXBUS -> R.drawable.ic_brand_flixbus
    TransactionIconType.BRAND_FORD -> R.drawable.ic_brand_ford
    TransactionIconType.BRAND_HEM -> R.drawable.ic_brand_hem
    TransactionIconType.BRAND_HYUNDAI -> R.drawable.ic_brand_hyundai
    TransactionIconType.BRAND_IONITY -> R.drawable.ic_brand_ionity
    TransactionIconType.BRAND_JET -> R.drawable.ic_brand_jet
    TransactionIconType.BRAND_LUFTHANSA -> R.drawable.ic_brand_lufthansa
    TransactionIconType.BRAND_MERCEDES -> R.drawable.ic_brand_mercedes
    TransactionIconType.BRAND_OPEL -> R.drawable.ic_brand_opel
    TransactionIconType.BRAND_RYANAIR -> R.drawable.ic_brand_ryanair
    TransactionIconType.BRAND_SIXT -> R.drawable.ic_brand_sixt
    TransactionIconType.BRAND_TESLA -> R.drawable.ic_brand_tesla
    TransactionIconType.BRAND_TOTALENERGIES -> R.drawable.ic_brand_totalenergies
    TransactionIconType.BRAND_TOYOTA -> R.drawable.ic_brand_toyota
    TransactionIconType.BRAND_TUI -> R.drawable.ic_brand_tui
    TransactionIconType.BRAND_UBER -> R.drawable.ic_brand_uber
    TransactionIconType.BRAND_VOLKSWAGEN -> R.drawable.ic_brand_volkswagen
    TransactionIconType.BRAND_SKODA -> R.drawable.ic_brand_skoda
    TransactionIconType.BRAND_INTERSPORT -> R.drawable.ic_brand_intersport
    TransactionIconType.BRAND_JACK_WOLFSKIN -> R.drawable.ic_brand_jack_wolfskin
    TransactionIconType.BRAND_NIKE -> R.drawable.ic_brand_nike
    TransactionIconType.BRAND_PRIMARK -> R.drawable.ic_brand_primark
    TransactionIconType.BRAND_PUMA -> R.drawable.ic_brand_puma
    TransactionIconType.BRAND_NORTH_FACE -> R.drawable.ic_brand_north_face
    TransactionIconType.BRAND_CHECK24 -> R.drawable.ic_brand_check24
    TransactionIconType.BRAND_CYBERPORT -> R.drawable.ic_brand_cyberport
    TransactionIconType.BRAND_GALAXUS -> R.drawable.ic_brand_galaxus
    TransactionIconType.BRAND_IDEALO -> R.drawable.ic_brand_idealo
    TransactionIconType.BRAND_NOTEBOOKSBILLIGER -> R.drawable.ic_brand_notebooksbilliger
    TransactionIconType.BRAND_SHEIN -> R.drawable.ic_brand_shein
    TransactionIconType.BRAND_TEMU -> R.drawable.ic_brand_temu
    TransactionIconType.BRAND_VINTED -> R.drawable.ic_brand_vinted
    TransactionIconType.BRAND_DPD -> R.drawable.ic_brand_dpd
    TransactionIconType.BRAND_FEDEX -> R.drawable.ic_brand_fedex
    TransactionIconType.BRAND_GLS -> R.drawable.ic_brand_gls
    TransactionIconType.BRAND_UPS -> R.drawable.ic_brand_ups
    TransactionIconType.BRAND_ARD_MEDIATHEK -> R.drawable.ic_brand_ard_mediathek
    TransactionIconType.BRAND_AUDIBLE -> R.drawable.ic_brand_audible
    TransactionIconType.BRAND_DAZN -> R.drawable.ic_brand_dazn
    TransactionIconType.BRAND_DEEZER -> R.drawable.ic_brand_deezer
    TransactionIconType.BRAND_DISNEY_PLUS -> R.drawable.ic_brand_disney_plus
    TransactionIconType.BRAND_JOYN -> R.drawable.ic_brand_joyn
    TransactionIconType.BRAND_NETFLIX -> R.drawable.ic_brand_netflix
    TransactionIconType.BRAND_PARAMOUNT_PLUS -> R.drawable.ic_brand_paramount_plus
    TransactionIconType.BRAND_RTL_PLUS -> R.drawable.ic_brand_rtl_plus
    TransactionIconType.BRAND_SPOTIFY -> R.drawable.ic_brand_spotify
    TransactionIconType.BRAND_TWITCH -> R.drawable.ic_brand_twitch
    TransactionIconType.BRAND_WOW_SKY -> R.drawable.ic_brand_wow_sky
    TransactionIconType.BRAND_ZDF_MEDIATHEK -> R.drawable.ic_brand_zdf_mediathek
    TransactionIconType.BRAND_DENNS -> R.drawable.ic_brand_denns
    TransactionIconType.BRAND_FUTTERHAUS -> R.drawable.ic_brand_futterhaus
    TransactionIconType.BRAND_APPLE -> R.drawable.ic_brand_apple
    TransactionIconType.BRAND_ASUS -> R.drawable.ic_brand_asus
    TransactionIconType.BRAND_BOSCH -> R.drawable.ic_brand_bosch
    TransactionIconType.BRAND_BRAUN -> R.drawable.ic_brand_braun
    TransactionIconType.BRAND_CANON -> R.drawable.ic_brand_canon
    TransactionIconType.BRAND_DELL -> R.drawable.ic_brand_dell
    TransactionIconType.BRAND_DYSON -> R.drawable.ic_brand_dyson
    TransactionIconType.BRAND_GOOGLE -> R.drawable.ic_brand_google
    TransactionIconType.BRAND_HP -> R.drawable.ic_brand_hp
    TransactionIconType.BRAND_LENOVO -> R.drawable.ic_brand_lenovo
    TransactionIconType.BRAND_LG -> R.drawable.ic_brand_lg
    TransactionIconType.BRAND_LOGITECH -> R.drawable.ic_brand_logitech
    TransactionIconType.BRAND_MICROSOFT -> R.drawable.ic_brand_microsoft
    TransactionIconType.BRAND_MIELE -> R.drawable.ic_brand_miele
    TransactionIconType.BRAND_NINTENDO -> R.drawable.ic_brand_nintendo
    TransactionIconType.BRAND_PHILIPS -> R.drawable.ic_brand_philips
    TransactionIconType.BRAND_SAMSUNG -> R.drawable.ic_brand_samsung
    TransactionIconType.BRAND_SIEMENS -> R.drawable.ic_brand_siemens
    TransactionIconType.BRAND_SONY -> R.drawable.ic_brand_sony
    TransactionIconType.BRAND_XIAOMI -> R.drawable.ic_brand_xiaomi
    TransactionIconType.BRAND_1UND1 -> R.drawable.ic_brand_1und1
    TransactionIconType.BRAND_BLAU -> R.drawable.ic_brand_blau
    TransactionIconType.BRAND_CONGSTAR -> R.drawable.ic_brand_congstar
    TransactionIconType.BRAND_FACEBOOK -> R.drawable.ic_brand_facebook
    TransactionIconType.BRAND_FREENET -> R.drawable.ic_brand_freenet
    TransactionIconType.BRAND_INSTAGRAM -> R.drawable.ic_brand_instagram
    TransactionIconType.BRAND_KLARMOBIL -> R.drawable.ic_brand_klarmobil
    TransactionIconType.BRAND_LINKEDIN -> R.drawable.ic_brand_linkedin
    TransactionIconType.BRAND_O2 -> R.drawable.ic_brand_o2
    TransactionIconType.BRAND_PINTEREST -> R.drawable.ic_brand_pinterest
    TransactionIconType.BRAND_REDDIT -> R.drawable.ic_brand_reddit
    TransactionIconType.BRAND_SIGNAL -> R.drawable.ic_brand_signal
    TransactionIconType.BRAND_SNAPCHAT -> R.drawable.ic_brand_snapchat
    TransactionIconType.BRAND_TELEGRAM -> R.drawable.ic_brand_telegram
    TransactionIconType.BRAND_TELEKOM -> R.drawable.ic_brand_telekom
    TransactionIconType.BRAND_TIKTOK -> R.drawable.ic_brand_tiktok
    TransactionIconType.BRAND_VODAFONE -> R.drawable.ic_brand_vodafone
    TransactionIconType.BRAND_WHATSAPP -> R.drawable.ic_brand_whatsapp
    TransactionIconType.BRAND_X_TWITTER -> R.drawable.ic_brand_x_twitter
    TransactionIconType.BRAND_YOUTUBE -> R.drawable.ic_brand_youtube
    TransactionIconType.BRAND_ALLIANZ -> R.drawable.ic_brand_allianz
    TransactionIconType.BRAND_AOK -> R.drawable.ic_brand_aok
    TransactionIconType.BRAND_AXA -> R.drawable.ic_brand_axa
    TransactionIconType.BRAND_BARMER -> R.drawable.ic_brand_barmer
    TransactionIconType.BRAND_DAK -> R.drawable.ic_brand_dak
    TransactionIconType.BRAND_DEBEKA -> R.drawable.ic_brand_debeka
    TransactionIconType.BRAND_ERGO -> R.drawable.ic_brand_ergo
    TransactionIconType.BRAND_GENERALI -> R.drawable.ic_brand_generali
    TransactionIconType.BRAND_HUK_COBURG -> R.drawable.ic_brand_huk_coburg
    TransactionIconType.BRAND_TK -> R.drawable.ic_brand_tk

    // Alltagsinstitutionen, Verträge, Wohnen, Energie & Behörden (81)
    TransactionIconType.BRAND_GLOBUS_BAUMARKT -> R.drawable.ic_brand_globus_baumarkt
    TransactionIconType.BRAND_HUK24 -> R.drawable.ic_brand_huk24
    TransactionIconType.BRAND_PLAYSTATION -> R.drawable.ic_brand_playstation
    TransactionIconType.BRAND_HELLWEG -> R.drawable.ic_brand_hellweg
    TransactionIconType.BRAND_SONDERPREIS_BAUMARKT -> R.drawable.ic_brand_sonderpreis_baumarkt
    TransactionIconType.BRAND_BAYWA -> R.drawable.ic_brand_baywa
    TransactionIconType.BRAND_WUERTH -> R.drawable.ic_brand_wuerth
    TransactionIconType.BRAND_BONPRIX -> R.drawable.ic_brand_bonprix
    TransactionIconType.BRAND_ASOS -> R.drawable.ic_brand_asos
    TransactionIconType.BRAND_SNIPES -> R.drawable.ic_brand_snipes
    TransactionIconType.BRAND_ESPRIT -> R.drawable.ic_brand_esprit
    TransactionIconType.BRAND_SOLIVER -> R.drawable.ic_brand_soliver
    TransactionIconType.BRAND_TOM_TAILOR -> R.drawable.ic_brand_tom_tailor
    TransactionIconType.BRAND_WELTBILD -> R.drawable.ic_brand_weltbild
    TransactionIconType.BRAND_SPORTSCHECK -> R.drawable.ic_brand_sportscheck
    TransactionIconType.BRAND_IDEE_CREATIVMARKT -> R.drawable.ic_brand_idee_creativmarkt
    TransactionIconType.BRAND_BOESNER -> R.drawable.ic_brand_boesner
    TransactionIconType.BRAND_THOMANN -> R.drawable.ic_brand_thomann
    TransactionIconType.BRAND_GAMESTOP -> R.drawable.ic_brand_gamestop
    TransactionIconType.BRAND_STEAM -> R.drawable.ic_brand_steam
    TransactionIconType.BRAND_LEGO -> R.drawable.ic_brand_lego
    TransactionIconType.BRAND_SMYTHS_TOYS -> R.drawable.ic_brand_smyths_toys
    TransactionIconType.BRAND_MCFIT -> R.drawable.ic_brand_mcfit
    TransactionIconType.BRAND_CLEVER_FIT -> R.drawable.ic_brand_clever_fit
    TransactionIconType.BRAND_FITX -> R.drawable.ic_brand_fitx
    TransactionIconType.BRAND_CINEMAXX -> R.drawable.ic_brand_cinemaxx
    TransactionIconType.BRAND_DWS -> R.drawable.ic_brand_dws
    TransactionIconType.BRAND_UNION_INVESTMENT -> R.drawable.ic_brand_union_investment
    TransactionIconType.BRAND_DEKABANK -> R.drawable.ic_brand_dekabank
    TransactionIconType.BRAND_RUV -> R.drawable.ic_brand_ruv
    TransactionIconType.BRAND_SCHWAEBISCH_HALL -> R.drawable.ic_brand_schwaebisch_hall
    TransactionIconType.BRAND_WUESTENROT -> R.drawable.ic_brand_wuestenrot
    TransactionIconType.BRAND_LBS -> R.drawable.ic_brand_lbs
    TransactionIconType.BRAND_RAISIN -> R.drawable.ic_brand_raisin
    TransactionIconType.BRAND_DRV -> R.drawable.ic_brand_drv
    TransactionIconType.BRAND_NATURSTROM -> R.drawable.ic_brand_naturstrom
    TransactionIconType.BRAND_GREEN_PLANET_ENERGY -> R.drawable.ic_brand_green_planet_energy
    TransactionIconType.BRAND_YELLO -> R.drawable.ic_brand_yello
    TransactionIconType.BRAND_EPRIMO -> R.drawable.ic_brand_eprimo
    TransactionIconType.BRAND_TIBBER -> R.drawable.ic_brand_tibber
    TransactionIconType.BRAND_OCTOPUS_ENERGY -> R.drawable.ic_brand_octopus_energy
    TransactionIconType.BRAND_MONTANA_ENERGIE -> R.drawable.ic_brand_montana_energie
    TransactionIconType.BRAND_MAINGAU -> R.drawable.ic_brand_maingau
    TransactionIconType.BRAND_GAEDEKE -> R.drawable.ic_brand_gaedeke
    TransactionIconType.BRAND_VONOVIA -> R.drawable.ic_brand_vonovia
    TransactionIconType.BRAND_LEG_IMMOBILIEN -> R.drawable.ic_brand_leg_immobilien
    TransactionIconType.BRAND_TAG_IMMOBILIEN -> R.drawable.ic_brand_tag_immobilien
    TransactionIconType.BRAND_DEUTSCHE_WOHNEN -> R.drawable.ic_brand_deutsche_wohnen
    TransactionIconType.BRAND_WGA_DRESDEN -> R.drawable.ic_brand_wga_dresden
    TransactionIconType.BRAND_WGJ_DRESDEN -> R.drawable.ic_brand_wgj_dresden
    TransactionIconType.BRAND_WGS_DRESDEN -> R.drawable.ic_brand_wgs_dresden
    TransactionIconType.BRAND_EWG_DRESDEN -> R.drawable.ic_brand_ewg_dresden
    TransactionIconType.BRAND_WID_DRESDEN -> R.drawable.ic_brand_wid_dresden
    TransactionIconType.BRAND_IMMOSCOUT24 -> R.drawable.ic_brand_immoscout24
    TransactionIconType.BRAND_IMMOWELT -> R.drawable.ic_brand_immowelt
    TransactionIconType.BRAND_WG_GESUCHT -> R.drawable.ic_brand_wg_gesucht
    TransactionIconType.BRAND_ISTA -> R.drawable.ic_brand_ista
    TransactionIconType.BRAND_TECHEM -> R.drawable.ic_brand_techem
    TransactionIconType.BRAND_BRUNATA_METRONA -> R.drawable.ic_brand_brunata_metrona
    TransactionIconType.BRAND_DOMCURA -> R.drawable.ic_brand_domcura
    TransactionIconType.BRAND_DEVK -> R.drawable.ic_brand_devk
    TransactionIconType.BRAND_SIGNAL_IDUNA -> R.drawable.ic_brand_signal_iduna
    TransactionIconType.BRAND_GOTHAER -> R.drawable.ic_brand_gothaer
    TransactionIconType.BRAND_PROVINZIAL -> R.drawable.ic_brand_provinzial
    TransactionIconType.BRAND_SV_SACHSEN -> R.drawable.ic_brand_sv_sachsen
    TransactionIconType.BRAND_COSMOSDIREKT -> R.drawable.ic_brand_cosmosdirekt
    TransactionIconType.BRAND_DA_DIREKT -> R.drawable.ic_brand_da_direkt
    TransactionIconType.BRAND_GETSAFE -> R.drawable.ic_brand_getsafe
    TransactionIconType.BRAND_CLARK -> R.drawable.ic_brand_clark
    TransactionIconType.BRAND_IKK_CLASSIC -> R.drawable.ic_brand_ikk_classic
    TransactionIconType.BRAND_BEITRAGSSERVICE -> R.drawable.ic_brand_beitragsservice
    TransactionIconType.BRAND_ELSTER -> R.drawable.ic_brand_elster
    TransactionIconType.BRAND_ARBEITSAGENTUR -> R.drawable.ic_brand_arbeitsagentur
    TransactionIconType.BRAND_JOBCENTER -> R.drawable.ic_brand_jobcenter
    TransactionIconType.BRAND_FAMILIENKASSE -> R.drawable.ic_brand_familienkasse
    TransactionIconType.BRAND_ZOLL -> R.drawable.ic_brand_zoll
    TransactionIconType.BRAND_KBA -> R.drawable.ic_brand_kba
    TransactionIconType.BRAND_BAMF -> R.drawable.ic_brand_bamf
    TransactionIconType.BRAND_IHK_HWK -> R.drawable.ic_brand_ihk_hwk
    TransactionIconType.BRAND_STADTREINIGUNG -> R.drawable.ic_brand_stadtreinigung
    TransactionIconType.BRAND_STADTENTWAESSERUNG -> R.drawable.ic_brand_stadtentwaesserung

    else -> null
}

/**
 * Rendert ein originalgetreues Marken-Logo im klaren Kachel-Stil (weißer Hintergrund + feiner Rahmen),
 * sodass es im hellen wie im dunklen Design scharf wirkt. Bei gewählter Wunschfarbe wird das Logo
 * mit farbigem Akzentrahmen und dezent getöntem Hintergrund eingefasst.
 */
@Composable
private fun CustomBitmapLogoBadge(
    bitmap: ImageBitmap,
    contentDescription: String,
    customColor: Color?,
    size: Dp,
    shape: RoundedCornerShape,
    modifier: Modifier
) {
    val bgColor = if (customColor != null) {
        lerp(Color.White, customColor, 0.16f)
    } else {
        Color.White
    }
    val border = if (customColor != null) {
        BorderStroke(2.25.dp, customColor)
    } else {
        BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    }
    val innerShape = RoundedCornerShape((size.value * 0.21f).dp)

    Surface(
        shape = shape,
        color = bgColor,
        border = border,
        modifier = modifier.size(size)
    ) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = if (customColor != null) {
                Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .clip(innerShape)
            } else {
                Modifier.fillMaxSize()
            }
        )
    }
}

@Composable
private fun BrandLogoDrawableBadge(
    @DrawableRes resId: Int,
    contentDescription: String,
    customColor: Color?,
    size: Dp,
    shape: RoundedCornerShape,
    modifier: Modifier
) {
    val bgColor = if (customColor != null) {
        lerp(Color.White, customColor, 0.16f)
    } else {
        Color.White
    }
    val border = if (customColor != null) {
        BorderStroke(2.25.dp, customColor)
    } else {
        BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    }
    val innerShape = RoundedCornerShape((size.value * 0.21f).dp)

    Surface(
        shape = shape,
        color = bgColor,
        border = border,
        modifier = modifier.size(size)
    ) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = if (customColor != null) {
                Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .clip(innerShape)
            } else {
                Modifier.fillMaxSize()
            }
        )
    }
}

@Composable
private fun VectorTopicBadge(
    icon: ImageVector,
    tint: Color,
    size: Dp,
    shape: RoundedCornerShape,
    modifier: Modifier
) {
    Surface(
        shape = shape,
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.24f)),
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size((size.value * 0.56f).dp)
            )
        }
    }
}

@Composable
private fun CatTopicBadge(tint: Color, size: Dp, shape: RoundedCornerShape, modifier: Modifier) {
    Surface(
        shape = shape,
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.26f)),
        modifier = modifier.size(size)
    ) {
        CatSilhouetteCanvas(
            catColor = tint,
            detailColor = Color(0xFFFFF8F0),
            modifier = Modifier
                .fillMaxSize()
                .padding((size.value * 0.15f).dp)
        )
    }
}

@Composable
private fun CatSilhouetteCanvas(
    catColor: Color,
    detailColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = this.size.width
        val h = this.size.height

        val leftEar = Path().apply {
            moveTo(w * 0.16f, h * 0.44f)
            lineTo(w * 0.14f, h * 0.08f)
            lineTo(w * 0.44f, h * 0.28f)
            close()
        }
        drawPath(leftEar, color = catColor)

        val rightEar = Path().apply {
            moveTo(w * 0.84f, h * 0.44f)
            lineTo(w * 0.86f, h * 0.08f)
            lineTo(w * 0.56f, h * 0.28f)
            close()
        }
        drawPath(rightEar, color = catColor)

        drawOval(
            color = catColor,
            topLeft = Offset(w * 0.12f, h * 0.25f),
            size = Size(w * 0.76f, h * 0.67f)
        )

        val eyeRadius = w * 0.065f
        drawCircle(color = detailColor, radius = eyeRadius, center = Offset(w * 0.36f, h * 0.54f))
        drawCircle(color = detailColor, radius = eyeRadius, center = Offset(w * 0.64f, h * 0.54f))

        val nose = Path().apply {
            moveTo(w * 0.44f, h * 0.66f)
            lineTo(w * 0.56f, h * 0.66f)
            lineTo(w * 0.50f, h * 0.74f)
            close()
        }
        drawPath(nose, color = detailColor)

        val whiskerStroke = maxOf(1.2f, w * 0.045f)
        drawLine(detailColor, Offset(w * 0.16f, h * 0.66f), Offset(w * 0.32f, h * 0.69f), strokeWidth = whiskerStroke, cap = StrokeCap.Round)
        drawLine(detailColor, Offset(w * 0.17f, h * 0.76f), Offset(w * 0.33f, h * 0.74f), strokeWidth = whiskerStroke, cap = StrokeCap.Round)
        drawLine(detailColor, Offset(w * 0.84f, h * 0.66f), Offset(w * 0.68f, h * 0.69f), strokeWidth = whiskerStroke, cap = StrokeCap.Round)
        drawLine(detailColor, Offset(w * 0.83f, h * 0.76f), Offset(w * 0.67f, h * 0.74f), strokeWidth = whiskerStroke, cap = StrokeCap.Round)
    }
}
