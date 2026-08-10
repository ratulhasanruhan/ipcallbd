# IP CALL BD — working notes

Android softphone, Kotlin + Compose, package com.appibrium.ipcallbd, minSdk 24.

Design source of truth: the approved 7-screen design (dark + light). Brand orange #FF6B00,
dark bg #141210, light bg #FAF7F3. Dialpad keys are 84dp circles — do not shrink them.

Rules:
- SIP goes through SipEngine only; no Compose code touches liblinphone directly.
- Every call must be reported to TelecomManager (self-managed) on API 26+.
- Never commit local.defaults.properties or google-services.json.
- Room schema changes need a migration; exportSchema is on.
