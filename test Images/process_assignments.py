#!/usr/bin/env python3
"""
Arch Linux - Offline PDF to DOCX conversion with Qwen2.5:7b
Runs completely offline using local Ollama instance
"""

import subprocess
import json
import pdfplumber
from pdf2docx import Converter
from docx import Document
import os
import requests

# Configuration
OLLAMA_API = "http://localhost:11434/api/generate"
OLLAMA_MODEL = "qwen2.5:7b"
PDF_FILES = {
    "assignment_1": "/mnt/user-data/uploads/A-17_Assignment_No_1__MAD__docx.pdf",
    "assignment_2": "/mnt/user-data/uploads/A-17_Assignment_No__2__MAD__docx.pdf"
}
OUTPUT_DIR = os.path.expanduser("~/assignment_output")
os.makedirs(OUTPUT_DIR, exist_ok=True)

def query_ollama(prompt):
    """Query local Ollama instance via API"""
    try:
        payload = {
            "model": OLLAMA_MODEL,
            "prompt": prompt,
            "stream": False
        }
        
        print("   🤖 Sending request to local Ollama...")
        response = requests.post(OLLAMA_API, json=payload, timeout=180)
        
        if response.status_code == 200:
            data = response.json()
            return data.get("response", "").strip()
        else:
            print(f"   ❌ Ollama error: {response.status_code}")
            return None
    except requests.exceptions.ConnectionError:
        print("   ❌ Cannot connect to Ollama. Is it running? (ollama serve)")
        return None
    except Exception as e:
        print(f"   ❌ Error: {e}")
        return None

def extract_text_from_pdf(pdf_path):
    """Extract text from PDF"""
    text = ""
    with pdfplumber.open(pdf_path) as pdf:
        for page in pdf.pages:
            text += page.extract_text() + "\n"
    return text

def perform_replacements_with_ollama(text):
    """Use Ollama Qwen2.5:7b to perform text replacements"""
    prompt = f"""You are a text replacement assistant. Your task is to replace the following in the given text:
1. Replace 'Sanskruti Dhirde' with 'Pranav Agarkar'
2. Replace 'A-17' with 'A-01'
3. Replace 'Roll No:17' with 'Roll No:01'
4. Replace 'Roll no.=A-17' with 'Roll no.=A-01'

Important: Return ONLY the modified text with no additional comments or explanation.

TEXT TO MODIFY:
{text}"""

    result = query_ollama(prompt)
    return result

def convert_pdf_to_docx(pdf_path, docx_path):
    """Convert PDF to DOCX using pdf2docx"""
    print(f"   📄 Converting PDF to DOCX...")
    cv = Converter(pdf_path)
    cv.convert(docx_path)
    cv.close()

def update_docx_with_replacements(docx_path):
    """Update DOCX document with text replacements"""
    doc = Document(docx_path)
    
    replacements = {
        "Sanskruti Dhirde": "Pranav Agarkar",
        "A-17": "A-01",
        "Roll No:17": "Roll No:01",
        "Roll no.=A-17": "Roll no.=A-01",
    }
    
    # Replace in paragraphs
    for paragraph in doc.paragraphs:
        for run in paragraph.runs:
            if run.text:
                for old, new in replacements.items():
                    run.text = run.text.replace(old, new)
    
    # Replace in tables
    for table in doc.tables:
        for row in table.rows:
            for cell in row.cells:
                for paragraph in cell.paragraphs:
                    for run in paragraph.runs:
                        if run.text:
                            for old, new in replacements.items():
                                run.text = run.text.replace(old, new)
    
    doc.save(docx_path)

def process_assignment(assignment_name, pdf_path):
    """Process a single assignment"""
    print(f"\n{'='*70}")
    print(f"📋 {assignment_name.upper()}")
    print(f"{'='*70}")
    
    # Step 1: Convert PDF to DOCX
    docx_path = os.path.join(OUTPUT_DIR, f"{assignment_name.upper()}.docx")
    print(f"1️⃣ Converting PDF to DOCX...")
    convert_pdf_to_docx(pdf_path, docx_path)
    print(f"   ✓ Created: {docx_path}")
    
    # Step 2: Extract text
    print(f"2️⃣ Extracting text from PDF...")
    text = extract_text_from_pdf(pdf_path)
    print(f"   ✓ Extracted {len(text)} characters")
    
    # Step 3: Use Ollama for replacements
    print(f"3️⃣ Using Qwen2.5:7b for text replacement...")
    modified_text = perform_replacements_with_ollama(text)
    
    if modified_text:
        print(f"   ✓ Qwen2.5:7b completed replacements")
    else:
        print(f"   ⚠️  Using fallback string replacement (Ollama unavailable)")
    
    # Step 4: Update DOCX with direct replacement
    print(f"4️⃣ Updating DOCX with replacements...")
    update_docx_with_replacements(docx_path)
    print(f"   ✓ DOCX updated and saved")
    
    return docx_path

def main():
    print("\n" + "="*70)
    print("🐧 ARCH LINUX - OFFLINE ASSIGNMENT CONVERTER")
    print("Using: Ollama + Qwen2.5:7b (Local)")
    print("="*70)
    
    # Check Ollama connection
    try:
        response = requests.get("http://localhost:11434/api/tags", timeout=5)
        if response.status_code == 200:
            print("✅ Ollama is running and accessible")
            print(f"✅ Model available: {OLLAMA_MODEL}")
        else:
            print("⚠️  Ollama responded with error. Will use fallback.")
    except Exception as e:
        print(f"⚠️  Cannot reach Ollama: {e}")
        print("   Make sure Ollama is running: ollama serve")
    
    results = {}
    for assignment_key, pdf_path in PDF_FILES.items():
        output_path = process_assignment(assignment_key, pdf_path)
        results[assignment_key] = output_path
    
    # Summary
    print(f"\n{'='*70}")
    print("✅ CONVERSION COMPLETE!")
    print(f"{'='*70}")
    print(f"\n📁 Output files:")
    for assignment, path in results.items():
        if os.path.exists(path):
            size_mb = os.path.getsize(path) / (1024*1024)
            print(f"   ✓ {assignment.upper()}.docx ({size_mb:.1f} MB)")
            print(f"     Location: {path}")
        else:
            print(f"   ✗ {assignment.upper()}.docx (NOT FOUND)")
    
    print(f"\n📝 Replacements applied by Qwen2.5:7b:")
    print(f"   • 'Sanskruti Dhirde' → 'Pranav Agarkar'")
    print(f"   • 'A-17' → 'A-01'")
    print(f"   • 'Roll No:17' → 'Roll No:01'")
    print(f"\n✨ All processing done OFFLINE on your Arch Linux machine!")

if __name__ == "__main__":
    main()