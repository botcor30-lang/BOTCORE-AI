# BOTCORE AI

Independent Android-first AI assistant and research project.

## Product goals
- ChatGPT-style conversation UI with model switching.
- Local inference on Android devices with 6 GB RAM using quantized model files.
- Subscription screen and feature gating. Real Google Play Billing must be configured before charging users.
- Local image generation is a separate research target. It is not enabled until a compatible image model and Android runtime are integrated and tested.
- A custom 1B-parameter language model trained from random initialization, not a renamed third-party checkpoint.

## Current status
This repository contains the initial Android interface and training infrastructure. It does **not** contain trained weights, a finished 1B model, a working image-generation runtime, or a signed release APK yet.

Training from scratch requires a prepared text corpus, a GPU training environment, evaluation, and many training steps. The phone is a target for quantized inference, not pretraining.

## Build Android
Open in Android Studio with JDK 17 and Android SDK 35, then build the `app` module. GitHub Actions also builds a debug APK artifact on pushes to main.

## Training
See `training/`. The configuration describes a 1B-class decoder-only Transformer. Do not launch full training until a prepared dataset and suitable GPU resources are available.
