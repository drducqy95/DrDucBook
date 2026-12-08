#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Model Weight Pruning Utility for Qwen 2.5 (0.5B & 1.5B)
Slices embed_tokens and lm_head weight matrices according to 5-language mapping
"""
import os
import sys
import json
import torch
import torch.nn as nn

def prune_model_embeddings_and_head(model, mapping_path: str):
    """
    Slices embed_tokens and lm_head to keep only the 5 target languages (En, Zh, Vi, Ja, Ko)
    and special tokens, reducing vocabulary from 151,643 to 131,546 tokens.
    """
    if not os.path.exists(mapping_path):
        raise FileNotFoundError(f"Mapping file not found: {mapping_path}")
        
    with open(mapping_path, "r", encoding="utf-8") as f:
        mapping = json.load(f)
        
    kept_ids = mapping["kept_old_ids"]
    new_vocab_size = len(kept_ids)
    old_vocab_size = model.config.vocab_size
    
    if old_vocab_size == new_vocab_size:
        print(f"[PRUNE] Model already matches pruned vocab size ({new_vocab_size}). Skipping.")
        return model
        
    print(f"[PRUNE] Slicing embeddings & LM head from {old_vocab_size:,} to {new_vocab_size:,} tokens...")
    
    # Slice embed_tokens
    old_embed = model.model.embed_tokens.weight.data
    device = old_embed.device
    dtype = old_embed.dtype
    kept_tensor = torch.tensor(kept_ids, dtype=torch.long, device=device)
    
    new_embed_data = old_embed[kept_tensor].clone()
    new_embed_module = nn.Embedding(new_vocab_size, model.config.hidden_size, device=device, dtype=dtype)
    new_embed_module.weight.data = new_embed_data
    model.model.embed_tokens = new_embed_module
    
    # Slice lm_head
    if hasattr(model, "lm_head") and model.lm_head is not None:
        old_lm_head = model.lm_head.weight.data
        new_lm_head_data = old_lm_head[kept_tensor].clone()
        new_lm_head_module = nn.Linear(model.config.hidden_size, new_vocab_size, bias=False, device=device, dtype=dtype)
        new_lm_head_module.weight.data = new_lm_head_data
        model.lm_head = new_lm_head_module
        
    # Update config
    model.config.vocab_size = new_vocab_size
    if hasattr(model.config, "pad_token_id") and model.config.pad_token_id is not None:
        if model.config.pad_token_id >= new_vocab_size:
            model.config.pad_token_id = new_vocab_size - 1
            
    print(f"[PRUNE] Pruning complete! Shaved {old_vocab_size - new_vocab_size:,} tokens ({(old_vocab_size - new_vocab_size) * model.config.hidden_size * 2 / 1e6:.1f}M params removed).")
    return model
