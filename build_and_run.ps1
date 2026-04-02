#!/usr/bin/env pwsh
# Build and Run script for Chess-Challenge Java port
# Usage: ./build_and_run.ps1 [command]
#   Commands:
#     build    - Compile all Java files
#     run      - Run the Program (requires build first)
#     clean    - Remove compiled output
#     test     - Run test suite
#     buildrun - Build AND run Program (default)

param(
    [string]$Command = "buildrun"
)

$ErrorActionPreference = "Stop"
$JavaDir = "$PSScriptRoot"
$OutDir = "$JavaDir/out"

function Build {
    Write-Host "=== Compiling Java files ===" -ForegroundColor Cyan
    
    # Clean previous build
    if (Test-Path $OutDir) {
        Remove-Item -Recurse -Force $OutDir
    }
    New-Item -ItemType Directory -Path $OutDir | Out-Null
    
    # Find all Java files
    $files = Get-ChildItem -Path $JavaDir -Recurse -Filter "*.java" | Select-Object -ExpandProperty FullName
    $fileCount = ($files | Measure-Object).Count
    Write-Host "Found $fileCount Java files to compile"
    
    # Compile with javac
    try {
        javac -d $OutDir $files 2>&1
        Write-Host "=== Build successful! ===" -ForegroundColor Green
    }
    catch {
        Write-Host "=== Build failed! ===" -ForegroundColor Red
        throw
    }
}

function Run {
    Write-Host "=== Running Program ===" -ForegroundColor Cyan
    java -cp $OutDir Framework.Application.Program
}

function Clean {
    Write-Host "=== Cleaning output directory ===" -ForegroundColor Cyan
    if (Test-Path $OutDir) {
        Remove-Item -Recurse -Force $OutDir
    }
    Write-Host "Clean complete" -ForegroundColor Green
}

function RunTests {
    Write-Host "=== Running Test Suite ===" -ForegroundColor Cyan
    java -cp $OutDir TestBatch1
}

function BuildAndRun {
    Build
    Run
}

switch ($Command.ToLower()) {
    "build" { Build }
    "run" { 
        if (-not (Test-Path $OutDir)) { 
            Write-Host "No build found. Building first..." -ForegroundColor Yellow
            Build 
        }
        Run 
    }
    "clean" { Clean }
    "test" { 
        if (-not (Test-Path $OutDir)) { Build }
        RunTests 
    }
    "buildrun" { BuildAndRun }
    default { BuildAndRun }
}
