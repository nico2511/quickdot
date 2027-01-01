# REPO_MAP.md — Index architectural Quickdot

Carte minimale pour orienter la lecture du code. Le source reste la vérité pour les signatures et la logique.

## Modules Gradle

`presentation/` — APK, activités, contrôleurs UI, injection Dagger, ressources — dépend de `domain`, `data`, `common`, `android-smsmms`
`domain/` — interactors, interfaces repository/manager, modèles métier, `Preferences` — sans Android UI
`data/` — implémentations repository, Realm, receivers, workers, alarmes SMS — implémente les contrats `domain`
`common/` — utilitaires partagés, extensions Android légères — utilisé par `presentation` et `data`
`android-smsmms/` — pile MMS/SMS bas niveau (AOSP) — appelée depuis `data` pour l’envoi et le parsing

## presentation — points d’entrée

`presentation/src/main/java/.../feature/main/` — liste des conversations, FAB, recherche — `ConversationRepository`
`presentation/src/main/java/.../feature/compose/` — rédaction, partage entrant, programmation — `ComposeViewModel`, `MessageRepository`
`presentation/src/main/java/.../feature/scheduled/` — file d’attente des SMS programmés — `ScheduledMessageRepository`
`presentation/src/main/java/.../feature/backup/` — écran sauvegarde/restauration — `BackupRepository`, `RestoreBackupService`
`presentation/src/main/java/.../feature/settings/` — préférences et thèmes (clair / sombre / noir OLED) — `Preferences`
`presentation/src/main/java/.../feature/blocking/` — règles de blocage — filtres et `BlockingRepository`
`presentation/src/main/java/.../common/Navigator.kt` — intents entre écrans (compose, backup, etc.)
`presentation/src/main/java/.../injection/` — graphe Dagger (`AppComponent`, modules Android)

## domain — logique métier

`domain/.../interactor/` — cas d’usage (ex. `SendNewMessage`, `AddScheduledMessage`, `PerformBackup`) — Rx `Flowable`
`domain/.../repository/*.kt` — contrats persistence (messages, conversations, sauvegardes, programmés)
`domain/.../manager/` — permissions, notifications, alarmes (interfaces)
`domain/.../model/` — entités Realm exposées à la présentation
`domain/.../util/Preferences.kt` — clés utilisateur via RxSharedPreferences

## data — persistence et système

`data/.../repository/BackupRepositoryImpl.kt` — export/import JSON SMS via SAF — `SyncRepository` après restauration
`data/.../repository/MessageRepositoryImpl.kt` — téléchargement provider SMS, envoi, alarmes retardées — `scheduleMessageAlarm`
`data/.../repository/ScheduledMessageRepositoryImpl.kt` — Realm + fichiers pièces jointes programmées
`data/.../manager/MessageAlarm.kt` — `AlarmManager` exact ou inexact selon permission
`data/.../receiver/` — `BootReceiver`, SMS entrants, livraison — resynchronise les alarmes programmées
`data/.../worker/` — tâches WorkManager (nettoyage, etc.)

## Tests et preuves UI

`presentation/src/test/java/.../test/ui/` — harnais Robolectric PNG (thèmes clair / sombre / noir OLED) — `UiScreenshotHarness`
`presentation/src/test/java/com/moez/QKSMS/` — tests unitaires ciblés par fonctionnalité