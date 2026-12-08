#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
ONNX Export & INT8 Dynamic Quantization for DrDucBook MiniRBT-h288 NER
Xuất mô hình PyTorch sang ONNX và lượng tử hóa INT8 tối ưu cho Android.
"""

import os
import sys
import torch
from transformers import BertConfig, BertForTokenClassification
import onnx
from onnxruntime.quantization import quantize_dynamic, QuantType

sys.stdout.reconfigure(encoding='utf-8')

def export_and_quantize(
    model_dir="models/drduc_minirbt_ner_v1",
    onnx_fp32_path="models/drduc_minirbt_ner_fp32.onnx",
    onnx_int8_path="models/drduc_minirbt_ner_int8.onnx"
):
    print("=" * 60)
    print("ONNX EXPORT & DYNAMIC QUANTIZATION PIPELINE")
    print("=" * 60)
    
    os.makedirs(os.path.dirname(onnx_fp32_path), exist_ok=True)
    
    # 1. Load trained PyTorch model
    print(f"Loading PyTorch model from {model_dir}...")
    if os.path.exists(model_dir):
        config = BertConfig.from_pretrained(model_dir)
        model = BertForTokenClassification.from_pretrained(model_dir, config=config)
    else:
        print(f"Model dir {model_dir} not found. Creating baseline MiniRBT-h288 config for export demo...")
        config = BertConfig(
            vocab_size=21128,
            hidden_size=288,
            num_hidden_layers=6,
            num_attention_heads=6,
            intermediate_size=1152,
            max_position_embeddings=512,
            num_labels=19
        )
        model = BertForTokenClassification(config)
        
    model.eval()

    # 2. Dummy Inputs
    batch_size = 1
    seq_len = 192
    dummy_input_ids = torch.randint(0, 21128, (batch_size, seq_len), dtype=torch.long)
    dummy_attention_mask = torch.ones((batch_size, seq_len), dtype=torch.long)

    # 3. Export to ONNX FP32
    print(f"\nExporting PyTorch model to ONNX: {onnx_fp32_path}...")
    torch.onnx.export(
        model,
        (dummy_input_ids, dummy_attention_mask),
        onnx_fp32_path,
        input_names=["input_ids", "attention_mask"],
        output_names=["logits"],
        dynamic_axes={
            "input_ids": {0: "batch_size", 1: "seq_len"},
            "attention_mask": {0: "batch_size", 1: "seq_len"},
            "logits": {0: "batch_size", 1: "seq_len"}
        },
        opset_version=17,
        do_constant_folding=True
    )
    
    fp32_size = os.path.getsize(onnx_fp32_path)
    print(f"-> ONNX FP32 Model exported successfully! Size: {fp32_size:,} bytes ({fp32_size/(1024*1024):.2f} MB)")

    # 4. INT8 Dynamic Quantization
    print(f"\nApplying Dynamic INT8 Quantization: {onnx_int8_path}...")
    quantize_dynamic(
        model_input=onnx_fp32_path,
        model_output=onnx_int8_path,
        weight_type=QuantType.QInt8,
        per_channel=True,
        reduce_range=False
    )
    
    int8_size = os.path.getsize(onnx_int8_path)
    compression_ratio = (1.0 - int8_size / fp32_size) * 100
    print(f"-> ONNX INT8 Quantized Model saved! Size: {int8_size:,} bytes ({int8_size/(1024*1024):.2f} MB)")
    print(f"-> Compression Ratio: {compression_ratio:.1f}% reduction in size!")

    print("\n" + "=" * 60)
    print("EXPORT & QUANTIZATION SUMMARY:")
    print("=" * 60)
    print(f"  Input Tensors:  input_ids [B, S], attention_mask [B, S]")
    print(f"  Output Tensor:  logits [B, S, 19]")
    print(f"  FP32 Footprint: {fp32_size / (1024*1024):.2f} MB")
    print(f"  INT8 Footprint: {int8_size / (1024*1024):.2f} MB (Mobile Ready!)")

if __name__ == "__main__":
    m_dir = sys.argv[1] if len(sys.argv) > 1 else "models/drduc_minirbt_ner_v1"
    fp32_p = sys.argv[2] if len(sys.argv) > 2 else "models/drduc_minirbt_ner_fp32.onnx"
    int8_p = sys.argv[3] if len(sys.argv) > 3 else "models/drduc_minirbt_ner_int8.onnx"
    export_and_quantize(model_dir=m_dir, onnx_fp32_path=fp32_p, onnx_int8_path=int8_p)
