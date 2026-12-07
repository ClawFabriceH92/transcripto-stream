# Transcripto Stream v0.15.4

APK **complet et signé** (binaires whisper.cpp + modèle Base embarqués).

## Correctif v0.15.4 — lisibilité des écrans

- **Contraste corrigé** : la puce « Whisper · local » passait sous le seuil de lisibilité en thème clair (4,44:1). Elle utilise désormais la couleur prévue pour son fond, 13,27:1 en clair et 7,20:1 en sombre. Tous les autres couples texte sur fond ont été mesurés et passent.
- **Textes trop petits** : les métadonnées utiles (durée, date, dossier, chiffré, état de conservation) passent de 11 à 12 sp, et les six tailles codées en dur sous 12 sp dans les Réglages sont remplacées par les styles du thème.
- **Plus de texte qui déborde** : les puces de statut sont limitées à une ligne avec ellipse, les lignes de puces défilent horizontalement, et les boutons trop larges pour un écran de 360 dp passent en FlowRow (exports Word/PDF/CSV, fournisseurs de synthèse, verrouillage).
- **Fiche d'enregistrement** : l'en-tête (lecteur, synthèse, questions, actions, chapitres) est passé dans la même liste défilante que la transcription. Sur téléphone, il occupait toute la hauteur utile et la transcription se réduisait à quelques pixels.
- **Écran PIN** : respect des zones sûres et défilement, plus de contenu coupé par la barre de navigation.
- Tests : 181 tests JVM, aucune régression.

# Transcripto Stream v0.15.3

APK **complet et signé** (binaires whisper.cpp + modèle Base embarqués).

## Correctif v0.15.3 — qualité de la transcription en direct

- **Contexte glissant** : chaque fenêtre est transcrite en donnant au modèle la fin du texte déjà validé, en plus du vocabulaire du cabinet. La ponctuation, les noms propres et la continuité des phrases s'en trouvent nettement améliorés, sans réintroduire de doublons puisque la fusion ne garde que la partie neuve.
- **Recommandation de modèle** : le modèle Base embarqué reste volontairement léger et produit des erreurs en français. Pour une qualité correcte en direct, télécharger **Small quantisé** dans Réglages → Modèle Whisper (190 Mo, nettement meilleur en français). Medium ou Large-v3 Turbo pour la transcription différée.
- Rappel de la v0.15.2 : conservation du texte toutes les 7 s, indicateur visible, récupération de session après plantage.

# Transcripto Stream v0.15.2

APK **complet et signé** (binaires whisper.cpp + modèle Base embarqués).

## Correctif v0.15.2 — la transcription est conservée pendant l'enregistrement

- **Conservation instantanée** : le texte est sauvegardé toutes les 7 secondes pendant la session (premier instantané à 2 secondes), à chaque marqueur ⚑ et à la mise en pause. Un plantage, une fermeture forcée ou une batterie vide ne coûtent plus la réunion entière. Le fichier de travail est nommé `rec_<horodatage>` et reste lisible par les versions précédentes.
- **Indicateur visible** : « Transcription conservée · 14:32:05 » s'affiche sur l'écran d'enregistrement, avec l'heure du dernier instantané, et un bandeau équivalent apparaît dans la liste. En cas d'échec d'écriture, l'indicateur passe en rouge et l'incident est journalisé.
- **Récupération au démarrage** : si une session a été interrompue, l'app propose de la récupérer, répare l'en-tête WAV et finalise l'enregistrement avec un nom daté.
- **Fin d'enregistrement fiable** : la dernière fenêtre audio est transcrite avant la fermeture (plus de perte des dernières secondes), l'arrêt ne bloque plus l'interface, le chiffrement du WAV et l'écriture du texte passent en arrière-plan.
- **Fusion du texte corrigée** : le recoupement entre deux fenêtres ignore désormais la casse et la ponctuation, ce qui supprime les phrases dupliquées à chaque fin de phrase.
- **Moteur Google** : une erreur réseau ou un service occupé ne laisse plus l'écran sur « Enregistrement » alors que plus rien n'est transcrit. La session s'arrête avec un message explicite, et les relances sont espacées.
- **Robustesse** : la boucle de transcription est protégée contre les exceptions du moteur, toute erreur non fatale est notée dans le journal des incidents, et un double appui sur « Arrêter » ne crée plus un second enregistrement.
- Tests : 181 tests JVM, dont 22 nouveaux sur la conservation, la fusion, la réparation WAV et la récupération de session.

# Transcripto Stream v0.15.1

APK **complet et signé** (binaires whisper.cpp + modèle Base embarqués).

> ⚠️ **Installation manuelle une seule fois** : la 0.15.0 n'arrivait pas à installer sa mise à jour (mécanique DownloadManager). Installe cet APK par-dessus l'app existante depuis cette page, tes enregistrements sont conservés. À partir de cette version, la mise à jour se fait toute seule dans l'app.

## Correctif v0.15.1 — la mise à jour s'installe vraiment

- **Téléchargement par l'app, plus par DownloadManager** : même mécanique que Note de frais. GitHub sert l'APK depuis un CDN après une chaîne de redirections que DownloadManager ne suivait pas, d'où des fichiers tronqués que l'installeur refusait (« problème lors de l'analyse du package »). L'APK est maintenant récupéré en direct (OkHttp), avec vérification de la taille et de l'en-tête « PK » avant de proposer l'installation.
- **Progression et boutons explicites** : Réglages → Mises à jour affiche le pourcentage de téléchargement, puis « Installer » ; si aucune version n'est encore téléchargée, « Télécharger ».
- **Rythme** : vérification au lancement puis toutes les heures (auparavant à 14 h fixes), téléchargement silencieux uniquement sur réseau non facturé.
- **Permission « installer des apps inconnues »** : le bouton ouvre l'écran système, et le bandeau reste visible tant que l'autorisation manque (cause classique d'un téléchargement sans installation).
- Tests : 4 tests de plus sur le rythme de vérification.

# Transcripto Stream v0.15.0

APK **complet et signé** (binaires whisper.cpp + modèle Base embarqués) : l'app fonctionne dès l'installation — Google immédiatement, Whisper local dès la fin du chargement du modèle.

> Mise à jour directe depuis toute version ≥ v0.2.5 (même signature, données conservées).

## Nouveautés v0.15.0 — synthèse par modèle du réseau, actions vers le tableur

- **Synthèse rédigée par un modèle local (Ollama)** : nouveau choix « Modèle du réseau » à côté de « Extraction locale » et « Claude (cloud) » (Réglages → Synthèse). Le verbatim part sur le serveur Ollama du réseau domestique, **jamais sur Internet** ; l'adresse et le modèle se règlent sur place, avec un bouton « Enregistrer et tester » qui indique le nombre de modèles installés ou l'erreur exacte. La consigne envoyée est exactement celle de Claude : seuls le fournisseur et le lieu de calcul changent. Serveur injoignable : retour à la synthèse locale, avec le message d'erreur affiché.
- **Export CSV des actions suivies** : bouton « Actions CSV » sur la fiche dossier. Une ligne par action avec dossier, enregistrement d'origine, date, action, responsable, échéance et statut (ouverte / faite) ; séparateur « ; » et BOM UTF-8, donc lecture directe dans Excel et LibreOffice. Pratique pour tenir un tableau de suivi de mission.
- Tests : 8 tests supplémentaires sur la requête et la lecture des réponses Ollama (transport factice, serveur injoignable, verbatim vide, actions ouvertes rappelées) et 7 sur le CSV (échappement, BOM, entêtes, dates).

# Transcripto Stream v0.14.0

APK **complet et signé** (binaires whisper.cpp + modèle Base embarqués) : l'app fonctionne dès l'installation — Google immédiatement, Whisper local dès la fin du chargement du modèle.

> Mise à jour directe depuis toute version ≥ v0.2.5 (même signature, données conservées). Les versions suivantes s'installeront automatiquement si « Mise à jour automatique » est active.

## Nouveautés v0.14.0 — intervenants par empreintes vocales, mémoire des voix

- **Intervenants reconnus à la voix** : la transcription différée (« Transcrire », import, lots) attribue chaque passage à un intervenant d'après une empreinte de sa voix (modèle de locuteur WeSpeaker CAM++ exécuté sur l'appareil, 28 Mo embarqués) au lieu de la seule hauteur de voix. Les passages d'au moins une seconde sont comparés entre eux et regroupés ; les plus courts suivent leur voisin. En cas de modèle indisponible, l'attribution par hauteur de voix reste le repli.
- **Mémoire des voix** : l'empreinte de chaque intervenant est conservée avec l'enregistrement (`.meta`, chiffré avec les textes si l'option est active). Quand un intervenant a été **nommé** sur la fiche, sa voix est reconnue dans les enregistrements suivants — ceux du même dossier en priorité — et son nom est proposé automatiquement, avec un message « Voix reconnues (à confirmer sur la fiche) ». Un nom n'est proposé qu'une fois par enregistrement et jamais par-dessus un nom déjà saisi.
- **Réglages → Comportement** : « Intervenants par empreintes vocales » (désactivable) et « Intervenants attendus » (Auto, 1, 2, 3, 4, 6) pour imposer le nombre d'intervenants d'un entretien à deux ou d'un comité.
- **Interface** : les libellés des écrans et les messages de l'app sont regroupés dans les ressources (`strings.xml`), première étape vers une version anglaise.
- Les enregistrements transcrits avant cette version gardent leur attribution par hauteur de voix et n'ont pas d'empreinte : relance « Transcrire » pour en profiter. Compte quelques dizaines de secondes de plus par heure d'audio pour le calcul des empreintes.

## Nouveautés v0.13.0 — moteur compilé à la source, relecture assistée

- **Moteur Whisper compilé à la source** : whisper.cpp (v1.9.4) est désormais un sous-module du dépôt, compilé par le build (NDK 27, arm64 socle `armv8-a` pour rester compatible avec tous les téléphones Android 10+, pages de 16 Ko) au lieu de binaires figés depuis la v0.2.5. **À valider sur ton appareil** : lance une transcription différée et un enregistrement Whisper ; en cas de souci, la v0.12.0 reste installable.
- **Confiance par passage** : chaque passage transcrit porte la probabilité moyenne du moteur (fichier `.json`), base de la relecture assistée.
- **Relecture assistée** : sur la fiche, la puce « Vérifier (n) » teinte les passages dont la confiance est sous 60 %, souligne montants, pourcentages et dates, et « Suivant » saute de passage douteux en passage douteux en calant la lecture. Réglage « Vérification par défaut » (Réglages → Comportement). Les exports Word et PDF indiquent le nombre de passages à vérifier et les marquent « (à vérifier) ». Les enregistrements transcrits avant cette version n'ont pas de confiance : relance « Transcrire ».

## v0.12.0 — dossiers, suivi des actions, import par lots

- **Suivi des actions à mener** : les puces « Actions à mener » de chaque synthèse (locale ou IA) deviennent des actions suivies sur la fiche — case à cocher, responsable, échéance (dates françaises reconnues : « avant le 15 mars », « fin juin », « T2 2026 », « d'ici 2 semaines »…), modification par touche, ajout manuel. Une nouvelle synthèse n'écrase pas ce qui est coché ; les exports Word et PDF gagnent une section « Actions à mener » avec l'état.
- **Synthèse IA au fil du dossier** : pour un enregistrement rattaché à un dossier, les actions encore ouvertes des enregistrements précédents sont fournies à Claude, qui signale celles traitées ou reconduites.
- **Fiche dossier** : touche la puce de dossier d'une carte (elle affiche le nombre d'actions à faire) ou le bouton sous le filtre de la liste — enregistrements du dossier, durée cumulée, intervenants rencontrés, **toutes les actions ouvertes** à cocher d'un seul endroit, renommer ou fusionner deux dossiers, **export Word/PDF du dossier entier** (page de garde, sommaire, une section par enregistrement, transcriptions en option).
- **Import par lots** : sélection de plusieurs fichiers (ou partage de plusieurs audios depuis une autre application) → dossier et type de mission choisis une fois, puis décodage, transcription et synthèse de chaque fichier l'un après l'autre, sous notification de progression « 3 sur 10 » avec bouton Annuler ; les erreurs d'un fichier n'arrêtent pas les suivants et sont listées à la fin.
- **Rappel de sauvegarde** : Réglages → Sauvegarde → « Me rappeler de sauvegarder » (7 ou 30 jours). Quand le délai est dépassé, un bandeau discret en haut de la liste mène à la sauvegarde. Rien ne tourne en arrière-plan.

## v0.11.0 — refonte du code, corrections synchronisées, APK allégé

- **Correction depuis l'écran principal synchronisée avec les passages** : quand le texte corrigé garde un horodatage par passage, les passages horodatés de la fiche (et les sous-titres) suivent la correction ligne à ligne ; sinon la fiche signale « passages non synchronisés » et propose de relancer « Transcrire ».
- **Horodatages homogènes au-delà d'une heure** (`hh:mm:ss`) sur l'écran principal, la fiche, les transcriptions et les exports — plus d'heures repliées dans le `.txt` des réunions longues.
- **Transcription en direct (seuil de volume)** : l'audio neuf est vérifié avant chaque prélèvement, comme avec la détection neuronale — plus de fenêtres perdues quand un tic tombe trop tôt.
- **Questions et synthèses IA plus réactives** : une seule connexion HTTP à l'API pour toute la session (recréée si la clé change), au lieu d'une poignée TLS à chaque appel.
- **Fiabilité** : une transcription ou des passages illisibles (clé perdue, fichier altéré) donnent un message explicite au lieu d'un appel à vide ou d'un « enregistrement trop court » ; le repli en clair d'une correction est signalé ; le modèle natif est bien libéré à la fermeture.
- **APK plus léger et plus rapide** : réduction et obscurcissement du code (R8) et retrait des ressources inutilisées sur la version publiée, avec les règles de conservation pour whisper.cpp, ONNX Runtime et le SDK Anthropic.

Sous le capot : le ViewModel de 3 300 lignes est découpé en collaborateurs testables (dépôt des enregistrements, transcription en direct, lecture, sauvegarde, assistant IA, modèles, exports) ; un seul chemin d'appel Claude avec transport injectable ; 111 tests JVM (dont Robolectric pour le journal des plantages) ; guide du dépôt `CLAUDE.md` pour les sessions suivantes.

## v0.10.0 — recherche dans les passages, chapitres, détection de parole neuronale

- **Recherche instantanée dans tous les passages** : la recherche de la liste trouve désormais les passages eux-mêmes, dans toutes les transcriptions (accents et casse ignorés, tous les termes exigés). Une section « Passages » affiche l'extrait avec les termes en gras, l'horodatage, l'intervenant et le dossier ; toucher un passage ouvre la fiche et cale la lecture dessus. L'index est en mémoire, reconstruit seulement pour les enregistrements modifiés : rien n'est stocké en clair, même avec le chiffrement des textes.
- **Chapitres automatiques** : sur la fiche, « Détecter les chapitres » découpe un long enregistrement en parties titrées — par Claude si l'IA est configurée, sinon sur l'appareil par bascule de vocabulaire (frontières espacées d'au moins deux minutes). Toucher un chapitre lance la lecture et fait défiler la transcription ; les chapitres figurent en sous-titres dans les exports Word et PDF.
- **Détection de parole neuronale (Silero VAD)** en mode Whisper : les phrases sont transcrites dès qu'elles se terminent (au lieu d'un tic fixe d'une seconde), les silences et bruits ne sont plus envoyés au moteur. Modèle ONNX embarqué (2,3 Mo), exécuté sur l'appareil ; si le runtime est indisponible, l'app revient automatiquement à la détection par volume. Désactivable dans Réglages → Reconnaissance.

## v0.9.0 — dossiers, intervenants nommés, exports Word/PDF, sécurité renforcée

### Organisation
- **Intervenants nommés** : sur la fiche, toucher « Intervenant 1 » pour lui donner un nom (« M. Martin (DG) »). Le nom s'applique à l'affichage, au partage, à la synthèse, aux questions à l'IA et aux exports ; la transcription brute garde les libellés génériques (renommable à tout moment).
- **Dossiers / clients** : chaque enregistrement peut être rattaché à un dossier (proposé à la fin de l'enregistrement, modifiable sur la fiche). La liste se filtre par dossier et la recherche porte aussi sur le dossier.
- **Correction d'un passage sur la fiche** : appui long sur un passage → texte corrigé (fichiers `.txt`, `.srt` et segments mis à jour, corrections antérieures préservées) et, au besoin, ajout du terme mal reconnu au vocabulaire personnalisé.

### Synthèse et IA
- **Gabarits de synthèse par type de mission** : Réunion, Clôture / révision (points par cycle, ajustements, pièces à obtenir), Contrôle interne (procédures, constats, risques, recommandations), AG / Conseil (ordre du jour, résolutions et votes), Entretien client (demandes, informations, conseils), Dictée / note (mise au propre du texte). Choix à la fin de l'enregistrement ou sur la fiche ; vaut pour la synthèse locale comme pour celle rédigée par Claude.
- **Questions à l'IA sur un enregistrement** (si la synthèse IA est configurée) : « Quel montant a été évoqué pour la provision ? », « Qui envoie la convention ? » — réponses tirées de la transcription, fil de questions conservé pendant la consultation, préfixe mis en cache côté API pour réduire le coût des questions suivantes.

### Exports
- **Export Word (.docx) et PDF** depuis la fiche ou le menu de la liste, vers l'emplacement de ton choix : page de garde (titre, dossier, date, durée, type de mission, intervenants, temps de parole, empreinte SHA-256), synthèse en rubriques, transcription par intervenant nommé avec horodatages. Sans bibliothèque tierce.

### Sécurité
- **Chiffrement des textes au repos** (Réglages → Stockage) : transcriptions, sous-titres, synthèses et métadonnées scellés (AES-256-GCM, clé AndroidKeyStore) comme les WAV ; conversion immédiate des fichiers existants ; partage et sauvegarde restent lisibles.
- **Déverrouillage biométrique** (empreinte, visage ou code de l'appareil) proposé d'emblée sur l'écran PIN, qui reste utilisable.
- **Verrouillage automatique** après 1, 5 ou 15 minutes en arrière-plan (ou au lancement seulement).

### Fiabilité
- **Journal local des incidents** (Réglages → À propos) : chaque plantage est consigné sur l'appareil (date, version, trace) — consultable, partageable en pièce jointe, effaçable. Rien n'est envoyé.

## v0.8.0 — synthèse de fin d'enregistrement

- **Synthèse proposée à la fin de chaque enregistrement** : une fois le nom choisi, un message propose de générer la synthèse. Elle est aussi disponible sur la carte du dernier enregistrement (« Générer la synthèse ») et sur la fiche de n'importe quel enregistrement (« Regénérer », « Copier »).
- **Synthèse locale, sans envoi de données** (par défaut) : points clés, décisions, actions à mener, points de vigilance, chiffres et dates cités, moments marqués ⭐, répartition de la parole, mots-clés — extraite de la transcription sur l'appareil, instantanément, hors ligne.
- **Synthèse rédigée par l'IA (option)** : dans Réglages → Synthèse, active « Synthèse rédigée par l'IA (Claude) » et renseigne ta clé API Anthropic (chiffrée sur l'appareil). Seul le texte de la transcription est envoyé, jamais l'audio ; choix du modèle (Opus 5 par défaut, Sonnet 5, Haiku 4.5) ; en cas d'erreur ou hors ligne, la synthèse locale prend le relais.
- La synthèse est enregistrée à côté de l'enregistrement (`.md`), **incluse dans le partage** (corps du message + pièce jointe), la sauvegarde chiffrée, le renommage et la suppression.

## v0.7.0 — interface professionnelle

- **Système visuel unifié** : palette Material 3 complète (surfaces tonales claires/sombres), typographie et formes définies une fois pour toute l'app — plus d'émojis en guise d'icônes, plus de tailles de texte au cas par cas.
- **Écran « Transcrire » repensé** : choix du moteur en boutons segmentés (Google · cloud / Whisper · local), carte de session avec état pulsant, chrono lisible (heures affichées au-delà de 60 min) et rappel de confidentialité, zone de transcription en direct aérée, gros bouton d'enregistrement avec halo, commandes Marqueur / Pause / Arrêter en pastilles.
- **Dernier enregistrement** : deux actions principales (Écouter, Transcrire), puce de vitesse à cycle (1× → 1,5× → 2× → 0,5×), aperçu de la transcription, menu pour copier / partager / corriger / supprimer, et accès direct à la fiche.
- **Liste** : recherche en pilule avec effacement, total des durées, en-têtes de jour épinglés au défilement, cartes avec avatar (audio / texte seul), métadonnées en puces (heure, durée, chiffré), états vides guidés (transcrire / importer, aucun résultat).
- **Fiche d'un enregistrement** : lecteur en carte (bouton lecture, position / durée, vitesse, curseur), actions Transcrire / Partager, transcription avec intervenants colorés et passage en cours surligné, bouton retour dans la barre.
- **Réglages** : sections en cartes avec icônes (transcription locale, reconnaissance, comportement, stockage & confidentialité, sauvegarde, sécurité, mises à jour, apparence, à propos), lignes à interrupteur cliquables en entier, sélecteurs segmentés (langue, rétention, thème), état des modèles Whisper explicite (actif / téléchargé / à télécharger).
- **Écran PIN** : marque, points de saisie et pavé numérique tonal.
- Transitions en fondu entre les onglets, bandeaux d'état (import, chargement ou erreur du modèle) homogènes.

## v0.6.0

- **Sauvegarde chiffrée exportable** (Réglages → Sauvegarde) : tous les enregistrements et transcriptions dans une archive protégée par phrase de passe, **restaurable sur un autre appareil** — jusqu'ici, un téléphone perdu = fichiers chiffrés irrécupérables (la clé AndroidKeyStore ne quitte pas l'appareil). Restauration jamais destructive (doublons suffixés).
- **Écran détail avec lecture synchronisée** : toucher un enregistrement dans la liste ouvre sa fiche — **toucher un passage cale l'audio dessus**, le passage en cours de lecture est surligné et suivi, curseur de position, re-transcription et partage sur place. (Les segments interactifs sont générés par « Transcrire » ; re-transcrivez vos anciens enregistrements pour en profiter.)
- **Résilience audio** : un appel entrant ou une app qui prend le micro **met l'enregistrement en pause automatiquement**, avec reprise à la fin ; si la capture meurt, l'enregistrement est arrêté proprement et sauvegardé au lieu d'un chrono qui tourne dans le vide.
- **Mode dictée** (Réglages, désactivé par défaut) : « point », « virgule », « à la ligne », « nouveau paragraphe »… dits à la voix sont convertis en ponctuation.

## v0.5.3

- **Fix du crash de l'écran Réglages** (permission `REQUEST_INSTALL_PACKAGES` manquante pour la vérification d'installation des mises à jour).
- **Écoute silencieuse** (Réglages, activée par défaut) : coupe les bips du système de reconnaissance Google pendant l'écoute ; le volume est rétabli à l'arrêt.
- **Boutons sans retour à la ligne** : « Transcrire », « Partager », « Corriger »… ne se coupent plus en plein mot.
- **Réglages réactifs** : chips, interrupteurs et curseur de gain reflètent immédiatement le choix.

## Nouveautés depuis la v0.2.5

### Transcription
- **Catalogue de modèles Whisper** (Réglages) : Small quantisé (recommandé, nettement meilleur en français), Small, Medium quantisé, Large-v3 Turbo quantisé — téléchargement en arrière-plan avec reprise, activation en un tap, repli automatique sur le modèle embarqué.
- **Re-transcription haute fidélité** : activez un meilleur modèle puis relancez « Transcrire » sur n'importe quel enregistrement.
- Transcription différée enrichie : horodatage, **[Intervenant 1/2]** (détection par la voix), **temps de parole par intervenant**, sous-titres **.srt**.
- **Marqueurs ⚑** pendant l'enregistrement (`[⭐mm:ss]`), **correction manuelle** du transcript, **empreinte SHA-256** du flux audio dans le `.txt` (valeur probante).
- Les transcriptions **Google ne se perdent plus** (entrées « texte seul » dans la liste).

### Import / export
- **Import d'audio externe** : bouton « Importer » ou « Partager vers Transcripto » depuis WhatsApp/Fichiers/dictaphone (m4a, mp3, ogg, amr, flac, wav) — décodage 100 % local puis transcription.
- **Export de l'audio (WAV)** vers l'emplacement de votre choix (Téléchargements, Drive…), déchiffré à la volée ; partage texte + .txt + WAV + .srt.

### Interface
- **Nouvelle icône** professionnelle (adaptative + thémée Android 13+).
- Barre de titre par écran, liste **groupée par jour**, menu ⋮ par enregistrement, tuile « Transcrire » dans les réglages rapides, raccourci d'appui long, thème bleu clair/sombre unifié, accessibilité TalkBack.
- **Google utilisable immédiatement** au lancement, même pendant le chargement du modèle Whisper.

### Fiabilité / sécurité
- Nombreux correctifs : renommage qui faisait disparaître des enregistrements, transcripts des fichiers chiffrés introuvables, permissions enchaînées en un seul appui, confirmations de suppression, PIN masqué, verrous anti-concurrence autour du moteur natif, contrôle d'espace disque, rétention RGPD étendue.
- **Mise à jour automatique** : interrupteur dans les Réglages + « Vérifier maintenant » (la permission INTERNET manquante qui bloquait silencieusement la vérification est corrigée).

---
Build : GitHub Actions (`release.yml`) — compilation vérifiée par CI et revue multi-agents avant fusion.
