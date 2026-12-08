#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Upload Multi-Task Story SFT Dataset (50,000 samples) to Kaggle Datasets
Dataset ID: drducqy/legado-story-sft-50k
"""

import os
import sys
import subprocess

sys.stdout.reconfigure(encoding='utf-8')

def main():
    print("=" * 70)
    print("TỰ ĐỘNG TẢI BỘ DỮ LIỆU SFT 50.000 MẪU LÊN KAGGLE DATASETS")
    print("=" * 70)
    
    data_dir = os.path.abspath(os.path.join("data", "sft"))
    meta_path = os.path.join(data_dir, "dataset-metadata.json")
    
    if not os.path.exists(meta_path):
        print(f"[ERROR] Không tìm thấy tệp metadata: {meta_path}")
        sys.exit(1)
        
    print(f"Thư mục nguồn dữ liệu: {data_dir}")
    orig_cwd = os.getcwd()
    os.chdir(data_dir)
    
    cmd = [
        "uv", "run", "--with", "kaggle", "--with", "six",
        "kaggle", "datasets", "create",
        "-p", ".",
        "-r", "zip"
    ]
    
    print(f"Chạy lệnh: {' '.join(cmd)}")
    result = subprocess.run(cmd, text=True)
    os.chdir(orig_cwd)
    
    if result.returncode == 0:
        print("\n[SUCCESS] Bộ dữ liệu SFT 50.000 mẫu đã được tạo thành công trên Kaggle!")
        print("URL tham chiếu: https://www.kaggle.com/datasets/drducqy/legado-story-sft-50k")
        print("Đường dẫn mount trong Kaggle Kernel: /kaggle/input/legado-story-sft-50k/")
    else:
        print(f"[WARN] Mã trả về: {result.returncode}")

if __name__ == "__main__":
    main()
