// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.compose.i18n

/**
 * Strings for the passkeys component (`user.passkeys.*`) in every shipped locale. The keys and strings match the
 * JavaScript SDK's translations, except `user.passkeys.error.unsupported`, which names the device rather than a
 * browser.
 */
internal object PasskeyStrings {
    /** English (en-US), the default. */
    val enUs: Map<String, String> =
        mapOf(
            "user.passkeys.heading" to "Passkeys",
            "user.passkeys.description" to "Sign in with your fingerprint, face or screen lock instead of a password.",
            "user.passkeys.empty" to "No passkeys yet.",
            "user.passkeys.unnamed" to "Passkey",
            "user.passkeys.add" to "Add a passkey",
            "user.passkeys.add.name.label" to "Passkey name",
            "user.passkeys.add.name.placeholder" to "For example, Work laptop",
            "user.passkeys.add.intro.description" to
                "You'll be asked to unlock this device with your fingerprint, face or screen lock. The passkey is saved to this device or your password manager.",
            "user.passkeys.add.intro.no_password" to "No password to remember or type",
            "user.passkeys.add.intro.phishing" to "Works only on this site, so it can't be phished",
            "user.passkeys.add.waiting.heading" to "Waiting for your device",
            "user.passkeys.add.waiting.description" to "Follow the prompt to verify it's you.",
            "user.passkeys.add.created.heading" to "Passkey created",
            "user.passkeys.add.created.description" to "Give it a name so you can tell your passkeys apart.",
            "user.passkeys.add.skip" to "Skip",
            "user.passkeys.add.save" to "Save",
            "user.passkeys.add.continue" to "Continue",
            "user.passkeys.cancel" to "Cancel",
            "user.passkeys.add.success" to "Passkey added.",
            "user.passkeys.remove" to "Remove",
            "user.passkeys.remove.confirm.heading" to "Remove passkey",
            "user.passkeys.remove.confirm.description" to "You won't be able to sign in with {name} anymore.",
            "user.passkeys.remove.confirm.last" to
                "This is your last passkey. You'll need another way to sign in, such as your password.",
            "user.passkeys.remove.success" to "Passkey removed.",
            "user.passkeys.error.load" to "Couldn't load your passkeys. Please try again.",
            "user.passkeys.error.add" to "Couldn't add the passkey. Please try again.",
            "user.passkeys.error.remove" to "Couldn't remove the passkey. Please try again.",
            "user.passkeys.error.cancelled" to "Adding the passkey was cancelled or timed out.",
            "user.passkeys.error.already_registered" to "This device already has a passkey for your account.",
            "user.passkeys.error.unsupported" to "This device doesn't support passkeys.",
            "user.passkeys.error.name_too_long" to "Use a name of 64 characters or fewer.",
            "user.passkeys.error.delegated" to "Passkeys can't be changed while acting on behalf of another user.",
            "user.passkeys.error.relying_party" to
                "Passkeys can't be added on this domain. Please contact your administrator.",
            "user.passkeys.error.forbidden" to
                "Your account can't change its passkeys right now. Please contact your administrator.",
            "user.passkeys.error.not_found" to "This passkey no longer exists.",
        )

    /** French (fr-FR). */
    val frFr: Map<String, String> =
        mapOf(
            "user.passkeys.heading" to "Clés d'accès",
            "user.passkeys.description" to
                "Connectez-vous avec votre empreinte, votre visage ou le verrouillage de l'écran au lieu d'un mot de passe.",
            "user.passkeys.empty" to "Vous n'avez encore ajouté aucune clé d'accès.",
            "user.passkeys.unnamed" to "Clé d'accès",
            "user.passkeys.add" to "Ajouter une clé d'accès",
            "user.passkeys.add.name.label" to "Nom",
            "user.passkeys.add.name.placeholder" to "Par exemple, Ordinateur du bureau",
            "user.passkeys.add.intro.description" to
                "Vous devrez déverrouiller cet appareil avec votre empreinte, votre visage ou le verrouillage de l'écran. La clé d'accès est enregistrée sur cet appareil ou dans votre gestionnaire de mots de passe.",
            "user.passkeys.add.intro.no_password" to "Aucun mot de passe à retenir ni à saisir",
            "user.passkeys.add.intro.phishing" to
                "Fonctionne uniquement sur ce site, elle ne peut donc pas être hameçonnée",
            "user.passkeys.add.waiting.heading" to "En attente de votre appareil",
            "user.passkeys.add.waiting.description" to "Suivez les instructions pour confirmer votre identité.",
            "user.passkeys.add.created.heading" to "Clé d'accès créée",
            "user.passkeys.add.created.description" to "Donnez-lui un nom pour distinguer vos clés d'accès.",
            "user.passkeys.add.skip" to "Ignorer",
            "user.passkeys.add.save" to "Enregistrer",
            "user.passkeys.add.continue" to "Continuer",
            "user.passkeys.cancel" to "Annuler",
            "user.passkeys.add.success" to "Clé d'accès ajoutée.",
            "user.passkeys.remove" to "Supprimer",
            "user.passkeys.remove.confirm.heading" to "Supprimer la clé d'accès",
            "user.passkeys.remove.confirm.description" to "Vous ne pourrez plus vous connecter avec {name}.",
            "user.passkeys.remove.confirm.last" to
                "C'est votre dernière clé d'accès. Vous aurez besoin d'un autre moyen de connexion, comme votre mot de passe.",
            "user.passkeys.remove.success" to "Clé d'accès supprimée.",
            "user.passkeys.error.load" to "Impossible de charger vos clés d'accès. Veuillez réessayer.",
            "user.passkeys.error.add" to "Impossible d'ajouter la clé d'accès. Veuillez réessayer.",
            "user.passkeys.error.remove" to "Impossible de supprimer la clé d'accès. Veuillez réessayer.",
            "user.passkeys.error.cancelled" to "L'ajout de la clé d'accès a été annulé ou a expiré.",
            "user.passkeys.error.already_registered" to "Cet appareil possède déjà une clé d'accès pour votre compte.",
            "user.passkeys.error.unsupported" to "Cet appareil ne prend pas en charge les clés d'accès.",
            "user.passkeys.error.name_too_long" to "Utilisez un nom de 64 caractères au maximum.",
            "user.passkeys.error.delegated" to
                "Les clés d'accès ne peuvent pas être modifiées lorsque vous agissez pour le compte d'un autre utilisateur.",
            "user.passkeys.error.relying_party" to
                "Les clés d'accès ne peuvent pas être ajoutées sur ce domaine. Veuillez contacter votre administrateur.",
            "user.passkeys.error.forbidden" to
                "Votre compte ne peut pas modifier ses clés d'accès pour le moment. Veuillez contacter votre administrateur.",
            "user.passkeys.error.not_found" to "Cette clé d'accès n'existe plus.",
        )

    /** Hindi (hi-IN). */
    val hiIn: Map<String, String> =
        mapOf(
            "user.passkeys.heading" to "पासकी",
            "user.passkeys.description" to "पासवर्ड के बजाय अपने फ़िंगरप्रिंट, चेहरे या स्क्रीन लॉक से साइन इन करें।",
            "user.passkeys.empty" to "आपने अभी तक कोई पासकी नहीं जोड़ी है।",
            "user.passkeys.unnamed" to "पासकी",
            "user.passkeys.add" to "पासकी जोड़ें",
            "user.passkeys.add.name.label" to "नाम",
            "user.passkeys.add.name.placeholder" to "उदाहरण के लिए, ऑफ़िस लैपटॉप",
            "user.passkeys.add.intro.description" to
                "आपसे अपने फ़िंगरप्रिंट, चेहरे या स्क्रीन लॉक से इस डिवाइस को अनलॉक करने के लिए कहा जाएगा। पासकी इस डिवाइस या आपके पासवर्ड मैनेजर में सहेजी जाती है।",
            "user.passkeys.add.intro.no_password" to "कोई पासवर्ड याद रखने या टाइप करने की ज़रूरत नहीं",
            "user.passkeys.add.intro.phishing" to "केवल इसी साइट पर काम करती है, इसलिए इसे फ़िश नहीं किया जा सकता",
            "user.passkeys.add.waiting.heading" to "आपके डिवाइस की प्रतीक्षा की जा रही है",
            "user.passkeys.add.waiting.description" to "अपनी पहचान सत्यापित करने के लिए निर्देशों का पालन करें।",
            "user.passkeys.add.created.heading" to "पासकी बनाई गई",
            "user.passkeys.add.created.description" to "इसे एक नाम दें ताकि आप अपनी पासकी को अलग पहचान सकें।",
            "user.passkeys.add.skip" to "छोड़ें",
            "user.passkeys.add.save" to "सहेजें",
            "user.passkeys.add.continue" to "जारी रखें",
            "user.passkeys.cancel" to "रद्द करें",
            "user.passkeys.add.success" to "पासकी जोड़ी गई।",
            "user.passkeys.remove" to "हटाएं",
            "user.passkeys.remove.confirm.heading" to "पासकी हटाएं",
            "user.passkeys.remove.confirm.description" to "आप अब {name} से साइन इन नहीं कर पाएंगे।",
            "user.passkeys.remove.confirm.last" to
                "यह आपकी आखिरी पासकी है। आपको साइन इन करने के लिए किसी और तरीके की ज़रूरत होगी, जैसे आपका पासवर्ड।",
            "user.passkeys.remove.success" to "पासकी हटाई गई।",
            "user.passkeys.error.load" to "आपकी पासकी लोड नहीं हो सकीं। कृपया फिर से कोशिश करें।",
            "user.passkeys.error.add" to "पासकी नहीं जोड़ी जा सकी। कृपया फिर से कोशिश करें।",
            "user.passkeys.error.remove" to "पासकी नहीं हटाई जा सकी। कृपया फिर से कोशिश करें।",
            "user.passkeys.error.cancelled" to "पासकी जोड़ना रद्द हो गया या समय समाप्त हो गया।",
            "user.passkeys.error.already_registered" to "इस डिवाइस पर आपके खाते के लिए पहले से एक पासकी है।",
            "user.passkeys.error.unsupported" to "यह डिवाइस पासकी का समर्थन नहीं करता।",
            "user.passkeys.error.name_too_long" to "64 या उससे कम अक्षरों वाला नाम इस्तेमाल करें।",
            "user.passkeys.error.delegated" to "किसी दूसरे उपयोगकर्ता की ओर से काम करते समय पासकी नहीं बदली जा सकतीं।",
            "user.passkeys.error.relying_party" to
                "इस डोमेन पर पासकी नहीं जोड़ी जा सकतीं। कृपया अपने व्यवस्थापक से संपर्क करें।",
            "user.passkeys.error.forbidden" to
                "आपका खाता अभी अपनी पासकी नहीं बदल सकता। कृपया अपने व्यवस्थापक से संपर्क करें।",
            "user.passkeys.error.not_found" to "यह पासकी अब मौजूद नहीं है।",
        )

    /** Japanese (ja-JP). */
    val jaJp: Map<String, String> =
        mapOf(
            "user.passkeys.heading" to "パスキー",
            "user.passkeys.description" to "パスワードの代わりに、指紋、顔、または画面ロックでサインインします。",
            "user.passkeys.empty" to "パスキーはまだ追加されていません。",
            "user.passkeys.unnamed" to "パスキー",
            "user.passkeys.add" to "パスキーを追加",
            "user.passkeys.add.name.label" to "名前",
            "user.passkeys.add.name.placeholder" to "例: 仕事用ノートPC",
            "user.passkeys.add.intro.description" to
                "指紋、顔、または画面ロックでこのデバイスのロックを解除するよう求められます。パスキーはこのデバイスまたはパスワードマネージャーに保存されます。",
            "user.passkeys.add.intro.no_password" to "パスワードを覚えたり入力したりする必要はありません",
            "user.passkeys.add.intro.phishing" to "このサイトでのみ機能するため、フィッシングされません",
            "user.passkeys.add.waiting.heading" to "デバイスを待っています",
            "user.passkeys.add.waiting.description" to "画面の指示に従って本人確認を行ってください。",
            "user.passkeys.add.created.heading" to "パスキーを作成しました",
            "user.passkeys.add.created.description" to "パスキーを見分けられるように名前を付けてください。",
            "user.passkeys.add.skip" to "スキップ",
            "user.passkeys.add.save" to "保存",
            "user.passkeys.add.continue" to "続行",
            "user.passkeys.cancel" to "キャンセル",
            "user.passkeys.add.success" to "パスキーを追加しました。",
            "user.passkeys.remove" to "削除",
            "user.passkeys.remove.confirm.heading" to "パスキーを削除",
            "user.passkeys.remove.confirm.description" to "{name} ではサインインできなくなります。",
            "user.passkeys.remove.confirm.last" to "これが最後のパスキーです。パスワードなど、別のサインイン方法が必要になります。",
            "user.passkeys.remove.success" to "パスキーを削除しました。",
            "user.passkeys.error.load" to "パスキーを読み込めませんでした。もう一度お試しください。",
            "user.passkeys.error.add" to "パスキーを追加できませんでした。もう一度お試しください。",
            "user.passkeys.error.remove" to "パスキーを削除できませんでした。もう一度お試しください。",
            "user.passkeys.error.cancelled" to "パスキーの追加がキャンセルされたか、タイムアウトしました。",
            "user.passkeys.error.already_registered" to "このデバイスには、すでにこのアカウントのパスキーがあります。",
            "user.passkeys.error.unsupported" to "このデバイスはパスキーに対応していません。",
            "user.passkeys.error.name_too_long" to "名前は64文字以内にしてください。",
            "user.passkeys.error.delegated" to "他のユーザーの代理で操作している間は、パスキーを変更できません。",
            "user.passkeys.error.relying_party" to "このドメインではパスキーを追加できません。管理者にお問い合わせください。",
            "user.passkeys.error.forbidden" to "現在、このアカウントではパスキーを変更できません。管理者にお問い合わせください。",
            "user.passkeys.error.not_found" to "このパスキーはもう存在しません。",
        )

    /** Portuguese (pt-BR). */
    val ptBr: Map<String, String> =
        mapOf(
            "user.passkeys.heading" to "Chaves de acesso",
            "user.passkeys.description" to "Entre com sua digital, rosto ou bloqueio de tela em vez de uma senha.",
            "user.passkeys.empty" to "Você ainda não adicionou nenhuma chave de acesso.",
            "user.passkeys.unnamed" to "Chave de acesso",
            "user.passkeys.add" to "Adicionar uma chave de acesso",
            "user.passkeys.add.name.label" to "Nome",
            "user.passkeys.add.name.placeholder" to "Por exemplo, Notebook do trabalho",
            "user.passkeys.add.intro.description" to
                "Você precisará desbloquear este dispositivo com sua impressão digital, rosto ou bloqueio de tela. A chave de acesso fica salva neste dispositivo ou no seu gerenciador de senhas.",
            "user.passkeys.add.intro.no_password" to "Nenhuma senha para lembrar ou digitar",
            "user.passkeys.add.intro.phishing" to "Funciona apenas neste site, por isso não pode ser alvo de phishing",
            "user.passkeys.add.waiting.heading" to "Aguardando seu dispositivo",
            "user.passkeys.add.waiting.description" to "Siga as instruções para confirmar que é você.",
            "user.passkeys.add.created.heading" to "Chave de acesso criada",
            "user.passkeys.add.created.description" to "Dê um nome a ela para diferenciar suas chaves de acesso.",
            "user.passkeys.add.skip" to "Pular",
            "user.passkeys.add.save" to "Salvar",
            "user.passkeys.add.continue" to "Continuar",
            "user.passkeys.cancel" to "Cancelar",
            "user.passkeys.add.success" to "Chave de acesso adicionada.",
            "user.passkeys.remove" to "Remover",
            "user.passkeys.remove.confirm.heading" to "Remover chave de acesso",
            "user.passkeys.remove.confirm.description" to "Você não poderá mais entrar com {name}.",
            "user.passkeys.remove.confirm.last" to
                "Esta é sua última chave de acesso. Você precisará de outra forma de entrar, como sua senha.",
            "user.passkeys.remove.success" to "Chave de acesso removida.",
            "user.passkeys.error.load" to "Não foi possível carregar suas chaves de acesso. Tente novamente.",
            "user.passkeys.error.add" to "Não foi possível adicionar a chave de acesso. Tente novamente.",
            "user.passkeys.error.remove" to "Não foi possível remover a chave de acesso. Tente novamente.",
            "user.passkeys.error.cancelled" to "A adição da chave de acesso foi cancelada ou expirou.",
            "user.passkeys.error.already_registered" to "Este dispositivo já tem uma chave de acesso para sua conta.",
            "user.passkeys.error.unsupported" to "Este dispositivo não oferece suporte a chaves de acesso.",
            "user.passkeys.error.name_too_long" to "Use um nome com até 64 caracteres.",
            "user.passkeys.error.delegated" to
                "As chaves de acesso não podem ser alteradas ao agir em nome de outro usuário.",
            "user.passkeys.error.relying_party" to
                "Não é possível adicionar chaves de acesso neste domínio. Entre em contato com o administrador.",
            "user.passkeys.error.forbidden" to
                "Sua conta não pode alterar as chaves de acesso no momento. Entre em contato com o administrador.",
            "user.passkeys.error.not_found" to "Esta chave de acesso não existe mais.",
        )

    /** Portuguese (pt-PT). */
    val ptPt: Map<String, String> =
        mapOf(
            "user.passkeys.heading" to "Chaves de acesso",
            "user.passkeys.description" to
                "Inicie sessão com a impressão digital, o rosto ou o bloqueio de ecrã em vez de uma palavra-passe.",
            "user.passkeys.empty" to "Ainda não adicionou nenhuma chave de acesso.",
            "user.passkeys.unnamed" to "Chave de acesso",
            "user.passkeys.add" to "Adicionar uma chave de acesso",
            "user.passkeys.add.name.label" to "Nome",
            "user.passkeys.add.name.placeholder" to "Por exemplo, Portátil do trabalho",
            "user.passkeys.add.intro.description" to
                "Ser-lhe-á pedido que desbloqueie este dispositivo com a sua impressão digital, rosto ou bloqueio de ecrã. A chave de acesso é guardada neste dispositivo ou no seu gestor de palavras-passe.",
            "user.passkeys.add.intro.no_password" to "Nenhuma palavra-passe para memorizar ou escrever",
            "user.passkeys.add.intro.phishing" to "Funciona apenas neste site, por isso não pode ser alvo de phishing",
            "user.passkeys.add.waiting.heading" to "A aguardar o seu dispositivo",
            "user.passkeys.add.waiting.description" to "Siga as instruções para confirmar que é você.",
            "user.passkeys.add.created.heading" to "Chave de acesso criada",
            "user.passkeys.add.created.description" to "Dê-lhe um nome para distinguir as suas chaves de acesso.",
            "user.passkeys.add.skip" to "Ignorar",
            "user.passkeys.add.save" to "Guardar",
            "user.passkeys.add.continue" to "Continuar",
            "user.passkeys.cancel" to "Cancelar",
            "user.passkeys.add.success" to "Chave de acesso adicionada.",
            "user.passkeys.remove" to "Remover",
            "user.passkeys.remove.confirm.heading" to "Remover chave de acesso",
            "user.passkeys.remove.confirm.description" to "Deixará de poder iniciar sessão com {name}.",
            "user.passkeys.remove.confirm.last" to
                "Esta é a sua última chave de acesso. Precisará de outra forma de iniciar sessão, como a sua palavra-passe.",
            "user.passkeys.remove.success" to "Chave de acesso removida.",
            "user.passkeys.error.load" to "Não foi possível carregar as suas chaves de acesso. Tente novamente.",
            "user.passkeys.error.add" to "Não foi possível adicionar a chave de acesso. Tente novamente.",
            "user.passkeys.error.remove" to "Não foi possível remover a chave de acesso. Tente novamente.",
            "user.passkeys.error.cancelled" to "A adição da chave de acesso foi cancelada ou expirou.",
            "user.passkeys.error.already_registered" to "Este dispositivo já tem uma chave de acesso para a sua conta.",
            "user.passkeys.error.unsupported" to "Este dispositivo não suporta chaves de acesso.",
            "user.passkeys.error.name_too_long" to "Utilize um nome com 64 caracteres ou menos.",
            "user.passkeys.error.delegated" to
                "As chaves de acesso não podem ser alteradas ao agir em nome de outro utilizador.",
            "user.passkeys.error.relying_party" to
                "Não é possível adicionar chaves de acesso neste domínio. Contacte o seu administrador.",
            "user.passkeys.error.forbidden" to
                "A sua conta não pode alterar as chaves de acesso neste momento. Contacte o seu administrador.",
            "user.passkeys.error.not_found" to "Esta chave de acesso já não existe.",
        )

    /** Sinhala (si-LK). */
    val siLk: Map<String, String> =
        mapOf(
            "user.passkeys.heading" to "මුරයතුරු",
            "user.passkeys.description" to "මුරපදයක් වෙනුවට ඔබේ ඇඟිලි සලකුණ, මුහුණ හෝ තිර අගුල මඟින් පුරනය වන්න.",
            "user.passkeys.empty" to "ඔබ තවමත් මුරයතුරු කිසිවක් එක් කර නැත.",
            "user.passkeys.unnamed" to "මුරයතුර",
            "user.passkeys.add" to "මුරයතුරක් එක් කරන්න",
            "user.passkeys.add.name.label" to "නම",
            "user.passkeys.add.name.placeholder" to "උදාහරණයක් ලෙස, කාර්යාල ලැප්ටොප්",
            "user.passkeys.add.intro.description" to
                "ඔබේ ඇඟිලි සලකුණ, මුහුණ හෝ තිර අගුල මඟින් මෙම උපාංගය අගුළු හැරීමට ඔබෙන් ඉල්ලනු ඇත. මුරයතුර මෙම උපාංගයේ හෝ ඔබේ මුරපද කළමනාකරුවේ සුරැකේ.",
            "user.passkeys.add.intro.no_password" to "මතක තබා ගැනීමට හෝ ටයිප් කිරීමට මුරපදයක් නැත",
            "user.passkeys.add.intro.phishing" to "මෙම අඩවියේ පමණක් ක්‍රියා කරන බැවින් එය තතුබෑමට ලක් කළ නොහැක",
            "user.passkeys.add.waiting.heading" to "ඔබේ උපාංගය සඳහා රැඳී සිටිමින්",
            "user.passkeys.add.waiting.description" to "එය ඔබ බව තහවුරු කිරීමට උපදෙස් අනුගමනය කරන්න.",
            "user.passkeys.add.created.heading" to "මුරයතුර සාදන ලදී",
            "user.passkeys.add.created.description" to "ඔබේ මුරයතුරු වෙන්කර හඳුනා ගැනීමට එයට නමක් දෙන්න.",
            "user.passkeys.add.skip" to "මඟ හරින්න",
            "user.passkeys.add.save" to "සුරකින්න",
            "user.passkeys.add.continue" to "ඉදිරියට",
            "user.passkeys.cancel" to "අවලංගු කරන්න",
            "user.passkeys.add.success" to "මුරයතුර එක් කළා.",
            "user.passkeys.remove" to "ඉවත් කරන්න",
            "user.passkeys.remove.confirm.heading" to "මුරයතුර ඉවත් කරන්න",
            "user.passkeys.remove.confirm.description" to "ඔබට තවදුරටත් {name} මඟින් පුරනය විය නොහැක.",
            "user.passkeys.remove.confirm.last" to
                "මෙය ඔබේ අවසන් මුරයතුරයි. පුරනය වීමට ඔබේ මුරපදය වැනි වෙනත් ක්‍රමයක් අවශ්‍ය වේ.",
            "user.passkeys.remove.success" to "මුරයතුර ඉවත් කළා.",
            "user.passkeys.error.load" to "ඔබේ මුරයතුරු පූරණය කළ නොහැකි විය. කරුණාකර නැවත උත්සාහ කරන්න.",
            "user.passkeys.error.add" to "මුරයතුර එක් කළ නොහැකි විය. කරුණාකර නැවත උත්සාහ කරන්න.",
            "user.passkeys.error.remove" to "මුරයතුර ඉවත් කළ නොහැකි විය. කරුණාකර නැවත උත්සාහ කරන්න.",
            "user.passkeys.error.cancelled" to "මුරයතුර එක් කිරීම අවලංගු විය හෝ කල් ඉකුත් විය.",
            "user.passkeys.error.already_registered" to "මෙම උපාංගයේ ඔබේ ගිණුම සඳහා දැනටමත් මුරයතුරක් ඇත.",
            "user.passkeys.error.unsupported" to "මෙම උපාංගය මුරයතුරු සඳහා සහාය නොදක්වයි.",
            "user.passkeys.error.name_too_long" to "අක්ෂර 64ක් හෝ ඊට අඩු නමක් භාවිත කරන්න.",
            "user.passkeys.error.delegated" to "වෙනත් පරිශීලකයෙකු වෙනුවෙන් ක්‍රියා කරන අතරතුර මුරයතුරු වෙනස් කළ නොහැක.",
            "user.passkeys.error.relying_party" to "මෙම වසමේ මුරයතුරු එක් කළ නොහැක. කරුණාකර ඔබේ පරිපාලක අමතන්න.",
            "user.passkeys.error.forbidden" to "ඔබේ ගිණුමට දැනට මුරයතුරු වෙනස් කළ නොහැක. කරුණාකර ඔබේ පරිපාලක අමතන්න.",
            "user.passkeys.error.not_found" to "මෙම මුරයතුර තවදුරටත් නොපවතී.",
        )

    /** Tamil (ta-IN). */
    val taIn: Map<String, String> =
        mapOf(
            "user.passkeys.heading" to "பாஸ்கீகள்",
            "user.passkeys.description" to
                "கடவுச்சொல்லுக்கு பதிலாக உங்கள் கைரேகை, முகம் அல்லது திரைப் பூட்டு மூலம் உள்நுழையுங்கள்.",
            "user.passkeys.empty" to "நீங்கள் இன்னும் எந்த பாஸ்கீயையும் சேர்க்கவில்லை.",
            "user.passkeys.unnamed" to "பாஸ்கீ",
            "user.passkeys.add" to "பாஸ்கீயைச் சேர்",
            "user.passkeys.add.name.label" to "பெயர்",
            "user.passkeys.add.name.placeholder" to "எடுத்துக்காட்டாக, அலுவலக லேப்டாப்",
            "user.passkeys.add.intro.description" to
                "உங்கள் கைரேகை, முகம் அல்லது திரைப் பூட்டு மூலம் இந்தச் சாதனத்தைத் திறக்கக் கேட்கப்படுவீர்கள். பாஸ்கீ இந்தச் சாதனத்தில் அல்லது உங்கள் கடவுச்சொல் நிர்வாகியில் சேமிக்கப்படும்.",
            "user.passkeys.add.intro.no_password" to "நினைவில் வைக்கவோ தட்டச்சு செய்யவோ கடவுச்சொல் இல்லை",
            "user.passkeys.add.intro.phishing" to "இந்தத் தளத்தில் மட்டுமே செயல்படும், எனவே ஃபிஷிங் செய்ய முடியாது",
            "user.passkeys.add.waiting.heading" to "உங்கள் சாதனத்திற்காகக் காத்திருக்கிறது",
            "user.passkeys.add.waiting.description" to "நீங்கள்தான் என்பதைச் சரிபார்க்க வழிமுறைகளைப் பின்பற்றவும்.",
            "user.passkeys.add.created.heading" to "பாஸ்கீ உருவாக்கப்பட்டது",
            "user.passkeys.add.created.description" to "உங்கள் பாஸ்கீகளை வேறுபடுத்தி அறிய இதற்கு ஒரு பெயர் கொடுங்கள்.",
            "user.passkeys.add.skip" to "தவிர்",
            "user.passkeys.add.save" to "சேமி",
            "user.passkeys.add.continue" to "தொடர்க",
            "user.passkeys.cancel" to "ரத்துசெய்",
            "user.passkeys.add.success" to "பாஸ்கீ சேர்க்கப்பட்டது.",
            "user.passkeys.remove" to "அகற்று",
            "user.passkeys.remove.confirm.heading" to "பாஸ்கீயை அகற்று",
            "user.passkeys.remove.confirm.description" to "இனி {name} மூலம் உள்நுழைய முடியாது.",
            "user.passkeys.remove.confirm.last" to
                "இது உங்கள் கடைசி பாஸ்கீ. உள்நுழைய உங்கள் கடவுச்சொல் போன்ற வேறு வழி தேவைப்படும்.",
            "user.passkeys.remove.success" to "பாஸ்கீ அகற்றப்பட்டது.",
            "user.passkeys.error.load" to "உங்கள் பாஸ்கீகளை ஏற்ற முடியவில்லை. மீண்டும் முயற்சிக்கவும்.",
            "user.passkeys.error.add" to "பாஸ்கீயைச் சேர்க்க முடியவில்லை. மீண்டும் முயற்சிக்கவும்.",
            "user.passkeys.error.remove" to "பாஸ்கீயை அகற்ற முடியவில்லை. மீண்டும் முயற்சிக்கவும்.",
            "user.passkeys.error.cancelled" to "பாஸ்கீ சேர்ப்பது ரத்துசெய்யப்பட்டது அல்லது நேரம் முடிந்தது.",
            "user.passkeys.error.already_registered" to
                "இந்தச் சாதனத்தில் உங்கள் கணக்கிற்கு ஏற்கனவே ஒரு பாஸ்கீ உள்ளது.",
            "user.passkeys.error.unsupported" to "இந்தச் சாதனம் பாஸ்கீகளை ஆதரிக்கவில்லை.",
            "user.passkeys.error.name_too_long" to "64 எழுத்துகள் அல்லது அதற்குக் குறைவான பெயரைப் பயன்படுத்தவும்.",
            "user.passkeys.error.delegated" to "மற்றொரு பயனரின் சார்பாகச் செயல்படும்போது பாஸ்கீகளை மாற்ற முடியாது.",
            "user.passkeys.error.relying_party" to
                "இந்த டொமைனில் பாஸ்கீகளைச் சேர்க்க முடியாது. உங்கள் நிர்வாகியைத் தொடர்பு கொள்ளவும்.",
            "user.passkeys.error.forbidden" to
                "உங்கள் கணக்கால் இப்போது பாஸ்கீகளை மாற்ற முடியாது. உங்கள் நிர்வாகியைத் தொடர்பு கொள்ளவும்.",
            "user.passkeys.error.not_found" to "இந்த பாஸ்கீ இனி இல்லை.",
        )

    /** Telugu (te-IN). */
    val teIn: Map<String, String> =
        mapOf(
            "user.passkeys.heading" to "పాస్‌కీలు",
            "user.passkeys.description" to
                "పాస్‌వర్డ్‌కు బదులుగా మీ వేలిముద్ర, ముఖం లేదా స్క్రీన్ లాక్‌తో సైన్ ఇన్ చేయండి.",
            "user.passkeys.empty" to "మీరు ఇంకా ఏ పాస్‌కీని జోడించలేదు.",
            "user.passkeys.unnamed" to "పాస్‌కీ",
            "user.passkeys.add" to "పాస్‌కీని జోడించండి",
            "user.passkeys.add.name.label" to "పేరు",
            "user.passkeys.add.name.placeholder" to "ఉదాహరణకు, ఆఫీస్ ల్యాప్‌టాప్",
            "user.passkeys.add.intro.description" to
                "మీ వేలిముద్ర, ముఖం లేదా స్క్రీన్ లాక్‌తో ఈ పరికరాన్ని అన్‌లాక్ చేయమని మిమ్మల్ని అడుగుతారు. పాస్‌కీ ఈ పరికరంలో లేదా మీ పాస్‌వర్డ్ మేనేజర్‌లో సేవ్ అవుతుంది.",
            "user.passkeys.add.intro.no_password" to "గుర్తుంచుకోవడానికి లేదా టైప్ చేయడానికి పాస్‌వర్డ్ అవసరం లేదు",
            "user.passkeys.add.intro.phishing" to "ఈ సైట్‌లో మాత్రమే పనిచేస్తుంది, కాబట్టి దీన్ని ఫిషింగ్ చేయలేరు",
            "user.passkeys.add.waiting.heading" to "మీ పరికరం కోసం వేచి ఉంది",
            "user.passkeys.add.waiting.description" to "మీరేనని ధృవీకరించడానికి సూచనలను అనుసరించండి.",
            "user.passkeys.add.created.heading" to "పాస్‌కీ సృష్టించబడింది",
            "user.passkeys.add.created.description" to "మీ పాస్‌కీలను వేరుగా గుర్తించడానికి దీనికి ఒక పేరు ఇవ్వండి.",
            "user.passkeys.add.skip" to "దాటవేయి",
            "user.passkeys.add.save" to "సేవ్ చేయి",
            "user.passkeys.add.continue" to "కొనసాగించండి",
            "user.passkeys.cancel" to "రద్దు చేయండి",
            "user.passkeys.add.success" to "పాస్‌కీ జోడించబడింది.",
            "user.passkeys.remove" to "తీసివేయండి",
            "user.passkeys.remove.confirm.heading" to "పాస్‌కీని తీసివేయండి",
            "user.passkeys.remove.confirm.description" to "మీరు ఇకపై {name}తో సైన్ ఇన్ చేయలేరు.",
            "user.passkeys.remove.confirm.last" to
                "ఇది మీ చివరి పాస్‌కీ. సైన్ ఇన్ చేయడానికి మీ పాస్‌వర్డ్ వంటి మరో మార్గం అవసరం.",
            "user.passkeys.remove.success" to "పాస్‌కీ తీసివేయబడింది.",
            "user.passkeys.error.load" to "మీ పాస్‌కీలను లోడ్ చేయలేకపోయాం. దయచేసి మళ్లీ ప్రయత్నించండి.",
            "user.passkeys.error.add" to "పాస్‌కీని జోడించలేకపోయాం. దయచేసి మళ్లీ ప్రయత్నించండి.",
            "user.passkeys.error.remove" to "పాస్‌కీని తీసివేయలేకపోయాం. దయచేసి మళ్లీ ప్రయత్నించండి.",
            "user.passkeys.error.cancelled" to "పాస్‌కీ జోడించడం రద్దు చేయబడింది లేదా సమయం ముగిసింది.",
            "user.passkeys.error.already_registered" to "ఈ పరికరంలో మీ ఖాతాకు ఇప్పటికే ఒక పాస్‌కీ ఉంది.",
            "user.passkeys.error.unsupported" to "ఈ పరికరం పాస్‌కీలకు మద్దతు ఇవ్వదు.",
            "user.passkeys.error.name_too_long" to "64 లేదా అంతకంటే తక్కువ అక్షరాల పేరును ఉపయోగించండి.",
            "user.passkeys.error.delegated" to "మరొక వినియోగదారు తరపున పని చేస్తున్నప్పుడు పాస్‌కీలను మార్చలేరు.",
            "user.passkeys.error.relying_party" to
                "ఈ డొమైన్‌లో పాస్‌కీలను జోడించలేరు. దయచేసి మీ నిర్వాహకుడిని సంప్రదించండి.",
            "user.passkeys.error.forbidden" to
                "ప్రస్తుతం మీ ఖాతా పాస్‌కీలను మార్చడం సాధ్యం కాదు. దయచేసి మీ నిర్వాహకుడిని సంప్రదించండి.",
            "user.passkeys.error.not_found" to "ఈ పాస్‌కీ ఇప్పుడు లేదు.",
        )
}
