import os
import re
from pathlib import Path

def find_cs_files(root_dir):
    """Recursively find all .cs files"""
    cs_files = []
    for dirpath, dirnames, filenames in os.walk(root_dir):
        for filename in filenames:
            if filename.endswith('.cs'):
                full_path = os.path.join(dirpath, filename)
                cs_files.append(full_path)
    return cs_files

def extract_filename_without_extension(filepath):
    """Get filename without .cs extension"""
    return os.path.splitext(os.path.basename(filepath))[0]

def extract_tokens(content):
    """Extract all identifier tokens from content"""
    # Match C# identifiers: letters, digits, underscores, starting with letter or underscore
    tokens = set(re.findall(r'\b[A-Za-z_][A-Za-z0-9_]*\b', content))
    return tokens

def find_dependencies(cs_files):
    """
    For each file, find which other class names appear IN that file.
    Returns dict: filepath -> set of dependency filenames (without .cs)
    """
    # Build set of all class names (filenames without .cs)
    all_class_names = set()
    for filepath in cs_files:
        class_name = extract_filename_without_extension(filepath)
        all_class_names.add(class_name)

    dependencies = {}

    for filepath in cs_files:
        try:
            with open(filepath, 'r', encoding='utf-8', errors='ignore') as f:
                content = f.read()

            # Extract all tokens from this file
            tokens = extract_tokens(content)

            # Find which class names appear in this file (excluding self)
            self_name = extract_filename_without_extension(filepath)
            deps = tokens.intersection(all_class_names)
            deps.discard(self_name)  # Remove self-reference

            dependencies[filepath] = deps
        except Exception as e:
            print(f"Error reading {filepath}: {e}")
            dependencies[filepath] = set()

    return dependencies

def main():
    # Use current directory as root
    root_dir = os.path.dirname(os.path.abspath(__file__))
    src_dir = os.path.join(root_dir, 'src')

    if not os.path.exists(src_dir):
        print(f"Error: src directory not found at {src_dir}")
        return

    print(f"Scanning {src_dir} for .cs files...")
    cs_files = find_cs_files(src_dir)
    print(f"Found {len(cs_files)} .cs files")

    print("Analyzing dependencies...")
    dependencies = find_dependencies(cs_files)

    print("\n" + "="*80)
    print("DEPENDENCY ANALYSIS RESULTS")
    print("="*80 + "\n")

    # Sort by path for consistent output
    sorted_files = sorted(dependencies.keys())

    for filepath in sorted_files:
        deps = dependencies[filepath]
        # Get relative path from src directory
        rel_path = os.path.relpath(filepath, src_dir)

        if deps:
            dep_list = ', '.join(sorted(deps))
            print(f"{rel_path}: {dep_list}")
        else:
            print(f"{rel_path}: (no dependencies)")

if __name__ == "__main__":
    main()
