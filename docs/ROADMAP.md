# BOTCORE AI roadmap

## Phase 1: app foundation
- [x] Android Compose shell and dark chat interface
- [x] Model picker UI
- [x] Subscription screen placeholder
- [x] Image-generation entry point placeholder
- [x] GitHub Actions debug APK workflow
- [ ] Persistent chat history and settings
- [ ] Streaming message renderer

## Phase 2: language model
- [x] Decoder-only architecture target near 1B parameters
- [x] Random-initialization pretraining entry point
- [x] BPE tokenizer training script
- [ ] Curated, licensed multilingual corpus
- [ ] GPU training run and loss/evaluation tracking
- [ ] Instruction tuning and safety evaluation
- [ ] Export and quantize weights for Android

## Phase 3: on-device runtime
- [ ] Integrate a mobile inference runtime
- [ ] Benchmark memory, speed, heat, and battery on 6 GB devices
- [ ] Add model download, checksum, storage, and update management

## Phase 4: product features
- [ ] Google Play Billing and server-side purchase validation
- [ ] Real subscription entitlements
- [ ] Research and integrate a separately optimized local image model
- [ ] Verify image generation quality and memory footprint on target devices

**Important:** checked items mean code scaffolding exists, not that a trained model or production feature is complete.
