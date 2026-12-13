"""From-scratch BOTCORE pretraining entry point. Requires a real GPU and prepared corpus."""
import argparse, os
from datasets import load_dataset
from transformers import AutoConfig, AutoModelForCausalLM, AutoTokenizer, DataCollatorForLanguageModeling, Trainer, TrainingArguments

def main():
    p = argparse.ArgumentParser()
    p.add_argument("--dataset", required=True, help="Local JSON/JSONL file with a text field")
    p.add_argument("--tokenizer", required=True, help="BOTCORE tokenizer directory")
    p.add_argument("--output", default="./runs/botcore-1b")
    p.add_argument("--steps", type=int, default=1000)
    p.add_argument("--batch-size", type=int, default=1)
    p.add_argument("--grad-accum", type=int, default=16)
    a = p.parse_args()
    if not os.path.exists(a.dataset): raise FileNotFoundError(a.dataset)
    tok = AutoTokenizer.from_pretrained(a.tokenizer, use_fast=True)
    if tok.pad_token is None: tok.pad_token = tok.eos_token
    cfg = AutoConfig.for_model("llama", vocab_size=len(tok), hidden_size=1792,
        intermediate_size=4864, num_hidden_layers=24, num_attention_heads=14,
        num_key_value_heads=14, max_position_embeddings=2048, tie_word_embeddings=False)
    model = AutoModelForCausalLM.from_config(cfg)  # random initialization; no imported pretrained weights
    params = sum(x.numel() for x in model.parameters())
    print(f"Initialized BOTCORE from random weights: {params:,} parameters")
    raw = load_dataset("json", data_files=a.dataset, split="train")
    def encode(batch): return tok(batch["text"], truncation=True, max_length=2048)
    data = raw.map(encode, batched=True, remove_columns=raw.column_names)
    args = TrainingArguments(output_dir=a.output, max_steps=a.steps,
        per_device_train_batch_size=a.batch_size, gradient_accumulation_steps=a.grad_accum,
        learning_rate=3e-4, warmup_steps=100, weight_decay=0.1, lr_scheduler_type="cosine",
        bf16=True, gradient_checkpointing=True, logging_steps=10, save_steps=250,
        save_total_limit=3, report_to="none")
    Trainer(model=model, args=args, train_dataset=data,
        data_collator=DataCollatorForLanguageModeling(tokenizer=tok, mlm=False)).train()
    model.save_pretrained(a.output); tok.save_pretrained(a.output)

if __name__ == "__main__": main()
