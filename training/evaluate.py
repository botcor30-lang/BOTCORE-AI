"""Basic next-token loss evaluation for a trained BOTCORE checkpoint."""
import argparse
from datasets import load_dataset
from transformers import AutoModelForCausalLM, AutoTokenizer
import torch

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--model",required=True)
    p.add_argument("--dataset",required=True)
    p.add_argument("--max-samples",type=int,default=256)
    a=p.parse_args()
    tok=AutoTokenizer.from_pretrained(a.model)
    model=AutoModelForCausalLM.from_pretrained(a.model)
    model.eval()
    ds=load_dataset("json",data_files=a.dataset,split="train").select(range(min(a.max_samples, len(load_dataset("json",data_files=a.dataset,split="train")))))
    losses=[]
    with torch.no_grad():
        for row in ds:
            batch=tok(row["text"],return_tensors="pt",truncation=True,max_length=1024)
            if batch["input_ids"].shape[1] < 2: continue
            loss=model(**batch,labels=batch["input_ids"]).loss.item()
            losses.append(loss)
    mean=sum(losses)/max(1,len(losses))
    print({"examples":len(losses),"mean_loss":mean,"perplexity":float(torch.exp(torch.tensor(mean)))})

if __name__=="__main__": main()
