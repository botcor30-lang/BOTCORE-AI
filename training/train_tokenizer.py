"""Train the project's own BPE tokenizer from a newline-delimited text corpus."""
import argparse
from tokenizers import Tokenizer, models, trainers, pre_tokenizers, decoders, normalizers

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--files",nargs="+",required=True,help="Plain UTF-8 text files")
    p.add_argument("--output",default="./tokenizer")
    p.add_argument("--vocab-size",type=int,default=32000)
    a=p.parse_args()
    tokenizer=Tokenizer(models.BPE(unk_token="[UNK]"))
    tokenizer.normalizer=normalizers.NFKC()
    tokenizer.pre_tokenizer=pre_tokenizers.ByteLevel(add_prefix_space=False)
    tokenizer.decoder=decoders.ByteLevel()
    trainer=trainers.BpeTrainer(vocab_size=a.vocab_size,special_tokens=[
        "[PAD]","[UNK]","[BOS]","[EOS]","[SYSTEM]","[USER]","[ASSISTANT]","[TOOL]"
    ],show_progress=True)
    tokenizer.train(a.files,trainer)
    tokenizer.save(a.output+"/tokenizer.json")

if __name__=="__main__": main()
