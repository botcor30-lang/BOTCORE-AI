# Local BOTCORE model runtime

The Android app now has a native llama.cpp bridge intended to load GGUF weights directly from app-private storage and run inference on the phone CPU. No API key, account, or remote inference endpoint is used by this engine.

## Model ownership
The intended BOTCORE checkpoint must be trained from random initialization using this repository's training pipeline, then exported to GGUF. The runtime can load compatible GGUF files, but it does not make an arbitrary checkpoint a BOTCORE-trained model.

## Device target
Initial settings are CPU-first, 1024-token context and a maximum 512 generated tokens. These are conservative starting values, not a performance guarantee. A quantized 1B model may fit a 6 GB Android device, but available RAM, context cache, Android overhead, and thermal throttling must be measured on the actual phone.

## Current limitations
- The GGUF import screen and full model-management UI still need to be connected.
- A trained BOTCORE checkpoint does not exist yet.
- Android NDK compilation and runtime behavior must pass CI/device testing before this is called a working APK.
- Local image generation is a separate model/runtime and is not included in this text-only engine.
