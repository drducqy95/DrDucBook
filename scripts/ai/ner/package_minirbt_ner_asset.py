import os
import json
import zipfile
import hashlib

def get_sha256(filepath):
    hasher = hashlib.sha256()
    with open(filepath, "rb") as f:
        while chunk := f.read(65536):
            hasher.update(chunk)
    return hasher.hexdigest()

def package_minirbt_ner():
    output_dir = "models/package"
    os.makedirs(output_dir, exist_ok=True)
    zip_path = os.path.join(output_dir, "legado-nlp-minirbt-h288-onnx.zip")

    model_src = "models/drduc_minirbt_ner_int8.onnx"
    vocab_src = "models/drduc_minirbt_ner_v1/vocab.txt"

    manifest = {
        "id": "nlp-minirbt-h288-onnx",
        "displayName": "DrDucBook MiniRBT-h288 NER ONNX INT8 (Multi-Genre Entity Extractor)",
        "version": "2.0.0",
        "framework": "onnxruntime",
        "quantization": "INT8",
        "labels": 19,
        "categories": 9,
        "files": {
            "model_int8.onnx": {
                "size": os.path.getsize(model_src),
                "sha256": get_sha256(model_src)
            },
            "vocab.txt": {
                "size": os.path.getsize(vocab_src),
                "sha256": get_sha256(vocab_src)
            }
        }
    }

    manifest_path = os.path.join(output_dir, "manifest.json")
    with open(manifest_path, "w", encoding="utf-8") as f:
        json.dump(manifest, f, indent=2, ensure_ascii=False)

    print(f"Packaging {zip_path}...")
    with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as zf:
        zf.write(manifest_path, "manifest.json")
        zf.write(model_src, "model_int8.onnx")
        zf.write(vocab_src, "vocab.txt")

    zip_size = os.path.getsize(zip_path)
    zip_sha256 = get_sha256(zip_path)

    print(f"Package created: {zip_path}")
    print(f"Size: {zip_size} bytes ({zip_size / (1024*1024):.2f} MB)")
    print(f"SHA-256: {zip_sha256}")
    print(f"Model INT8 SHA-256: {manifest['files']['model_int8.onnx']['sha256']}")
    print(f"Vocab SHA-256: {manifest['files']['vocab.txt']['sha256']}")

    return zip_size, zip_sha256

if __name__ == "__main__":
    package_minirbt_ner()
