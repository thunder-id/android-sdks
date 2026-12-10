// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose.i18n

/**
 * Strings for the active sessions components (`user.sessions.*`) in every shipped locale. The keys and strings match
 * the JavaScript SDK's translations.
 */
internal object SessionStrings {
    /** English (en-US), the default. */
    val enUs: Map<String, String> =
        mapOf(
            "user.sessions.heading" to "Active sessions",
            "user.sessions.summary" to "{count} active sessions · revoke any you don’t recognize",
            "user.sessions.summary.only" to "This is your only active session",
            "user.sessions.current" to "This device",
            "user.sessions.ip" to "IP address",
            "user.sessions.signed_in" to "Signed in",
            "user.sessions.unknown" to "Unknown",
            "user.sessions.device" to "{browser} on {os}",
            "user.sessions.unknown_device" to "Unknown device",
            "user.sessions.last_active" to "Last active",
            "user.sessions.applications" to "Applications",
            "user.sessions.applications.scroll_left" to "Scroll applications left",
            "user.sessions.applications.scroll_right" to "Scroll applications right",
            "user.sessions.revoke" to "Revoke",
            "user.sessions.revoke_session" to "Revoke session",
            "user.sessions.revoke_others" to "Revoke all others",
            "user.sessions.revoke_others.confirm" to "Revoke all other sessions? You’ll stay signed in here.",
            "user.sessions.revoke.confirm" to "Revoke the session on {device}?",
            "user.sessions.cancel" to "Cancel",
            "user.sessions.empty" to "No active sessions.",
            "user.sessions.load.error" to "An error occurred while loading your sessions. Please try again.",
            "user.sessions.revoke.error" to "An error occurred while revoking the session. Please try again.",
        )

    /** French (fr-FR). */
    val frFr: Map<String, String> =
        mapOf(
            "user.sessions.heading" to "Sessions actives",
            "user.sessions.summary" to "{count} sessions actives · révoquez celles que vous ne reconnaissez pas",
            "user.sessions.summary.only" to "Ceci est votre seule session active",
            "user.sessions.current" to "Cet appareil",
            "user.sessions.ip" to "Adresse IP",
            "user.sessions.signed_in" to "Connexion",
            "user.sessions.unknown" to "Inconnu",
            "user.sessions.device" to "{browser} sur {os}",
            "user.sessions.unknown_device" to "Appareil inconnu",
            "user.sessions.last_active" to "Dernière activité",
            "user.sessions.applications" to "Applications",
            "user.sessions.applications.scroll_left" to "Faire défiler les applications vers la gauche",
            "user.sessions.applications.scroll_right" to "Faire défiler les applications vers la droite",
            "user.sessions.revoke" to "Révoquer",
            "user.sessions.revoke_session" to "Révoquer la session",
            "user.sessions.revoke_others" to "Révoquer toutes les autres",
            "user.sessions.revoke_others.confirm" to
                "Révoquer toutes les autres sessions ? Vous resterez connecté ici.",
            "user.sessions.revoke.confirm" to "Révoquer la session sur {device} ?",
            "user.sessions.cancel" to "Annuler",
            "user.sessions.empty" to "Aucune session active.",
            "user.sessions.load.error" to
                "Une erreur est survenue lors du chargement de vos sessions. Veuillez réessayer.",
            "user.sessions.revoke.error" to
                "Une erreur est survenue lors de la révocation de la session. Veuillez réessayer.",
        )

    /** Hindi (hi-IN). */
    val hiIn: Map<String, String> =
        mapOf(
            "user.sessions.heading" to "सक्रिय सत्र",
            "user.sessions.summary" to "{count} सक्रिय सत्र · जिन्हें आप नहीं पहचानते उन्हें निरस्त करें",
            "user.sessions.summary.only" to "यह आपका एकमात्र सक्रिय सत्र है",
            "user.sessions.current" to "यह डिवाइस",
            "user.sessions.ip" to "IP पता",
            "user.sessions.signed_in" to "साइन इन किया",
            "user.sessions.unknown" to "अज्ञात",
            "user.sessions.device" to "{os} पर {browser}",
            "user.sessions.unknown_device" to "अज्ञात डिवाइस",
            "user.sessions.last_active" to "अंतिम बार सक्रिय",
            "user.sessions.applications" to "एप्लिकेशन",
            "user.sessions.applications.scroll_left" to "एप्लिकेशन बाईं ओर स्क्रॉल करें",
            "user.sessions.applications.scroll_right" to "एप्लिकेशन दाईं ओर स्क्रॉल करें",
            "user.sessions.revoke" to "निरस्त करें",
            "user.sessions.revoke_session" to "सत्र निरस्त करें",
            "user.sessions.revoke_others" to "अन्य सभी निरस्त करें",
            "user.sessions.revoke_others.confirm" to "अन्य सभी सत्र निरस्त करें? आप यहाँ साइन इन रहेंगे।",
            "user.sessions.revoke.confirm" to "{device} पर सत्र निरस्त करें?",
            "user.sessions.cancel" to "रद्द करें",
            "user.sessions.empty" to "कोई सक्रिय सत्र नहीं।",
            "user.sessions.load.error" to "आपके सत्र लोड करते समय एक त्रुटि हुई। कृपया पुनः प्रयास करें।",
            "user.sessions.revoke.error" to "सत्र निरस्त करते समय एक त्रुटि हुई। कृपया पुनः प्रयास करें।",
        )

    /** Japanese (ja-JP). */
    val jaJp: Map<String, String> =
        mapOf(
            "user.sessions.heading" to "アクティブなセッション",
            "user.sessions.summary" to "{count} 件のアクティブなセッション · 心当たりのないものは無効化してください",
            "user.sessions.summary.only" to "これが唯一のアクティブなセッションです",
            "user.sessions.current" to "このデバイス",
            "user.sessions.ip" to "IP アドレス",
            "user.sessions.signed_in" to "ログイン日時",
            "user.sessions.unknown" to "不明",
            "user.sessions.device" to "{os} の {browser}",
            "user.sessions.unknown_device" to "不明なデバイス",
            "user.sessions.last_active" to "最終アクティブ",
            "user.sessions.applications" to "アプリケーション",
            "user.sessions.applications.scroll_left" to "アプリケーションを左にスクロール",
            "user.sessions.applications.scroll_right" to "アプリケーションを右にスクロール",
            "user.sessions.revoke" to "無効化",
            "user.sessions.revoke_session" to "セッションを無効化",
            "user.sessions.revoke_others" to "他のすべてを無効化",
            "user.sessions.revoke_others.confirm" to "他のすべてのセッションを無効化しますか？このデバイスはログインしたままです。",
            "user.sessions.revoke.confirm" to "{device} のセッションを無効化しますか？",
            "user.sessions.cancel" to "キャンセル",
            "user.sessions.empty" to "アクティブなセッションはありません。",
            "user.sessions.load.error" to "セッションの読み込み中にエラーが発生しました。もう一度お試しください。",
            "user.sessions.revoke.error" to "セッションの無効化中にエラーが発生しました。もう一度お試しください。",
        )

    /** Portuguese, Brazil (pt-BR). */
    val ptBr: Map<String, String> =
        mapOf(
            "user.sessions.heading" to "Sessões ativas",
            "user.sessions.summary" to "{count} sessões ativas · revogue as que você não reconhece",
            "user.sessions.summary.only" to "Esta é sua única sessão ativa",
            "user.sessions.current" to "Este dispositivo",
            "user.sessions.ip" to "Endereço IP",
            "user.sessions.signed_in" to "Conectado em",
            "user.sessions.unknown" to "Desconhecido",
            "user.sessions.device" to "{browser} no {os}",
            "user.sessions.unknown_device" to "Dispositivo desconhecido",
            "user.sessions.last_active" to "Última atividade",
            "user.sessions.applications" to "Aplicativos",
            "user.sessions.applications.scroll_left" to "Rolar aplicativos para a esquerda",
            "user.sessions.applications.scroll_right" to "Rolar aplicativos para a direita",
            "user.sessions.revoke" to "Revogar",
            "user.sessions.revoke_session" to "Revogar sessão",
            "user.sessions.revoke_others" to "Revogar todas as outras",
            "user.sessions.revoke_others.confirm" to "Revogar todas as outras sessões? Você continuará conectado aqui.",
            "user.sessions.revoke.confirm" to "Revogar a sessão em {device}?",
            "user.sessions.cancel" to "Cancelar",
            "user.sessions.empty" to "Nenhuma sessão ativa.",
            "user.sessions.load.error" to "Ocorreu um erro ao carregar suas sessões. Tente novamente.",
            "user.sessions.revoke.error" to "Ocorreu um erro ao revogar a sessão. Tente novamente.",
        )

    /** Portuguese, Portugal (pt-PT). */
    val ptPt: Map<String, String> =
        mapOf(
            "user.sessions.heading" to "Sessões ativas",
            "user.sessions.summary" to "{count} sessões ativas · revogue as que não reconhece",
            "user.sessions.summary.only" to "Esta é a sua única sessão ativa",
            "user.sessions.current" to "Este dispositivo",
            "user.sessions.ip" to "Endereço IP",
            "user.sessions.signed_in" to "Sessão iniciada",
            "user.sessions.unknown" to "Desconhecido",
            "user.sessions.device" to "{browser} em {os}",
            "user.sessions.unknown_device" to "Dispositivo desconhecido",
            "user.sessions.last_active" to "Última atividade",
            "user.sessions.applications" to "Aplicações",
            "user.sessions.applications.scroll_left" to "Deslocar aplicações para a esquerda",
            "user.sessions.applications.scroll_right" to "Deslocar aplicações para a direita",
            "user.sessions.revoke" to "Revogar",
            "user.sessions.revoke_session" to "Revogar sessão",
            "user.sessions.revoke_others" to "Revogar todas as outras",
            "user.sessions.revoke_others.confirm" to
                "Revogar todas as outras sessões? Continuará com sessão iniciada aqui.",
            "user.sessions.revoke.confirm" to "Revogar a sessão em {device}?",
            "user.sessions.cancel" to "Cancelar",
            "user.sessions.empty" to "Nenhuma sessão ativa.",
            "user.sessions.load.error" to "Ocorreu um erro ao carregar as suas sessões. Tente novamente.",
            "user.sessions.revoke.error" to "Ocorreu um erro ao revogar a sessão. Tente novamente.",
        )

    /** Sinhala (si-LK). */
    val siLk: Map<String, String> =
        mapOf(
            "user.sessions.heading" to "සක්‍රිය සැසි",
            "user.sessions.summary" to "සක්‍රිය සැසි {count} · ඔබ හඳුනා නොගන්නා ඒවා අහෝසි කරන්න",
            "user.sessions.summary.only" to "මෙය ඔබගේ එකම සක්‍රිය සැසියයි",
            "user.sessions.current" to "මෙම උපාංගය",
            "user.sessions.ip" to "IP ලිපිනය",
            "user.sessions.signed_in" to "පුරනය වූයේ",
            "user.sessions.unknown" to "නොදනී",
            "user.sessions.device" to "{os} මත {browser}",
            "user.sessions.unknown_device" to "නොදන්නා උපාංගය",
            "user.sessions.last_active" to "අවසන් වරට සක්‍රිය",
            "user.sessions.applications" to "යෙදුම්",
            "user.sessions.applications.scroll_left" to "යෙදුම් වමට අනුචලනය කරන්න",
            "user.sessions.applications.scroll_right" to "යෙදුම් දකුණට අනුචලනය කරන්න",
            "user.sessions.revoke" to "අහෝසි කරන්න",
            "user.sessions.revoke_session" to "සැසිය අහෝසි කරන්න",
            "user.sessions.revoke_others" to "අනෙක් සියල්ල අහෝසි කරන්න",
            "user.sessions.revoke_others.confirm" to "අනෙක් සියලු සැසි අහෝසි කරන්නද? ඔබ මෙහි පුරනය වී සිටිනු ඇත.",
            "user.sessions.revoke.confirm" to "{device} හි සැසිය අහෝසි කරන්නද?",
            "user.sessions.cancel" to "අවලංගු කරන්න",
            "user.sessions.empty" to "සක්‍රිය සැසි නොමැත.",
            "user.sessions.load.error" to "ඔබගේ සැසි පූරණය කිරීමේදී දෝෂයක් ඇති විය. කරුණාකර නැවත උත්සාහ කරන්න.",
            "user.sessions.revoke.error" to "සැසිය අහෝසි කිරීමේදී දෝෂයක් ඇති විය. කරුණාකර නැවත උත්සාහ කරන්න.",
        )

    /** Tamil (ta-IN). */
    val taIn: Map<String, String> =
        mapOf(
            "user.sessions.heading" to "செயலில் உள்ள அமர்வுகள்",
            "user.sessions.summary" to "{count} செயலில் உள்ள அமர்வுகள் · நீங்கள் அறியாதவற்றைத் திரும்பப் பெறவும்",
            "user.sessions.summary.only" to "இது உங்கள் ஒரே செயலில் உள்ள அமர்வு",
            "user.sessions.current" to "இந்தச் சாதனம்",
            "user.sessions.ip" to "IP முகவரி",
            "user.sessions.signed_in" to "உள்நுழைந்தது",
            "user.sessions.unknown" to "தெரியவில்லை",
            "user.sessions.device" to "{os} இல் {browser}",
            "user.sessions.unknown_device" to "அறியப்படாத சாதனம்",
            "user.sessions.last_active" to "கடைசியாக செயலில்",
            "user.sessions.applications" to "பயன்பாடுகள்",
            "user.sessions.applications.scroll_left" to "பயன்பாடுகளை இடதுபுறம் உருட்டு",
            "user.sessions.applications.scroll_right" to "பயன்பாடுகளை வலதுபுறம் உருட்டு",
            "user.sessions.revoke" to "திரும்பப் பெறு",
            "user.sessions.revoke_session" to "அமர்வைத் திரும்பப் பெறு",
            "user.sessions.revoke_others" to "மற்ற அனைத்தையும் திரும்பப் பெறு",
            "user.sessions.revoke_others.confirm" to
                "மற்ற எல்லா அமர்வுகளையும் திரும்பப் பெறவா? நீங்கள் இங்கே உள்நுழைந்தே இருப்பீர்கள்.",
            "user.sessions.revoke.confirm" to "{device} இல் உள்ள அமர்வைத் திரும்பப் பெறவா?",
            "user.sessions.cancel" to "ரத்துசெய்",
            "user.sessions.empty" to "செயலில் உள்ள அமர்வுகள் இல்லை.",
            "user.sessions.load.error" to "உங்கள் அமர்வுகளை ஏற்றும்போது பிழை ஏற்பட்டது. மீண்டும் முயற்சிக்கவும்.",
            "user.sessions.revoke.error" to "அமர்வைத் திரும்பப் பெறும்போது பிழை ஏற்பட்டது. மீண்டும் முயற்சிக்கவும்.",
        )

    /** Telugu (te-IN). */
    val teIn: Map<String, String> =
        mapOf(
            "user.sessions.heading" to "సక్రియ సెషన్‌లు",
            "user.sessions.summary" to "{count} సక్రియ సెషన్‌లు · మీకు తెలియని వాటిని ఉపసంహరించండి",
            "user.sessions.summary.only" to "ఇది మీ ఏకైక సక్రియ సెషన్",
            "user.sessions.current" to "ఈ పరికరం",
            "user.sessions.ip" to "IP చిరునామా",
            "user.sessions.signed_in" to "సైన్ ఇన్ అయ్యారు",
            "user.sessions.unknown" to "తెలియదు",
            "user.sessions.device" to "{os} లో {browser}",
            "user.sessions.unknown_device" to "తెలియని పరికరం",
            "user.sessions.last_active" to "చివరిగా సక్రియం",
            "user.sessions.applications" to "అప్లికేషన్‌లు",
            "user.sessions.applications.scroll_left" to "అప్లికేషన్‌లను ఎడమకు స్క్రోల్ చేయండి",
            "user.sessions.applications.scroll_right" to "అప్లికేషన్‌లను కుడికి స్క్రోల్ చేయండి",
            "user.sessions.revoke" to "ఉపసంహరించండి",
            "user.sessions.revoke_session" to "సెషన్‌ను ఉపసంహరించండి",
            "user.sessions.revoke_others" to "ఇతర అన్నింటినీ ఉపసంహరించండి",
            "user.sessions.revoke_others.confirm" to
                "మిగతా అన్ని సెషన్‌లను ఉపసంహరించాలా? మీరు ఇక్కడ సైన్ ఇన్ అయ్యే ఉంటారు.",
            "user.sessions.revoke.confirm" to "{device}లోని సెషన్‌ను ఉపసంహరించాలా?",
            "user.sessions.cancel" to "రద్దు చేయండి",
            "user.sessions.empty" to "సక్రియ సెషన్‌లు లేవు.",
            "user.sessions.load.error" to
                "మీ సెషన్‌లను లోడ్ చేస్తున్నప్పుడు లోపం సంభవించింది. దయచేసి మళ్లీ ప్రయత్నించండి.",
            "user.sessions.revoke.error" to
                "సెషన్‌ను ఉపసంహరిస్తున్నప్పుడు లోపం సంభవించింది. దయచేసి మళ్లీ ప్రయత్నించండి.",
        )
}
