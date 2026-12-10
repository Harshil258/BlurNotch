$refResDir = "C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\referenceapp\decompiled\resources\res\layout"
$refSrcDir = "C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\referenceapp\decompiled\sources"
$reportFile = "C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\tools\reference_island_layouts_audit.txt"

$files = Get-ChildItem -Path $refResDir | Where-Object { ($_.Name -like "layout_notch_big_*" -or $_.Name -like "layout_floating_*") -and $_.Name -notlike "*cric_score*" } | Sort-Object Name

$sb = New-Object System.Text.StringBuilder
[void]$sb.AppendLine("=== REFERENCE ISLAND LAYOUTS AUDIT ($($files.Count) files) ===")
[void]$sb.AppendLine("")

# Preload java file map
Write-Host "Scanning Java/Kotlin source references..."
$javaFiles = Get-ChildItem -Path $refSrcDir -Recurse -Include "*.java", "*.kt" -ErrorAction SilentlyContinue

foreach ($f in $files) {
    $layoutName = [System.IO.Path]::GetFileNameWithoutExtension($f.Name)
    Write-Host "Analyzing $($f.Name)..."
    [void]$sb.AppendLine("================================================================================")
    [void]$sb.AppendLine("FILE: $($f.Name)")
    
    # Find matching java references
    $matchedJava = @()
    foreach ($jf in $javaFiles) {
        $content = [System.IO.File]::ReadAllText($jf.FullName)
        if ($content -match "\bR\.layout\.$layoutName\b") {
            $rel = $jf.FullName.Substring($refSrcDir.Length + 1)
            $matchedJava += $rel
        }
    }
    $refsStr = if ($matchedJava.Count -gt 0) { $matchedJava -join ", " } else { "None found" }
    [void]$sb.AppendLine("JAVA/KOTLIN REFS: $refsStr")
    [void]$sb.AppendLine("--------------------------------------------------------------------------------")
    
    try {
        [xml]$x = Get-Content -Path $f.FullName -Raw
        $root = $x.DocumentElement
        [void]$sb.AppendLine("Root: <$($root.Name)>")
        foreach ($attr in $root.Attributes) {
            [void]$sb.AppendLine("  $($attr.LocalName) = $($attr.Value)")
        }
        
        function Walk-Node($node, $depth) {
            $indent = "  " * $depth
            foreach ($child in $node.ChildNodes) {
                if ($child.NodeType -eq [System.Xml.XmlNodeType]::Element) {
                    $tag = $child.Name.Split('.')[-1]
                    $id = $child.GetAttribute("id", "http://schemas.android.com/apk/res/android")
                    if ($id -match "/(.+)$") { $id = $matches[1] }
                    $w = $child.GetAttribute("layout_width", "http://schemas.android.com/apk/res/android")
                    $h = $child.GetAttribute("layout_height", "http://schemas.android.com/apk/res/android")
                    $grav = $child.GetAttribute("gravity", "http://schemas.android.com/apk/res/android")
                    $pad = $child.GetAttribute("padding", "http://schemas.android.com/apk/res/android")
                    $tsize = $child.GetAttribute("textSize", "http://schemas.android.com/apk/res/android")
                    $tcol = $child.GetAttribute("textColor", "http://schemas.android.com/apk/res/android")
                    $src = $child.GetAttribute("src", "http://schemas.android.com/apk/res/android")
                    $bg = $child.GetAttribute("background", "http://schemas.android.com/apk/res/android")
                    $tagAttr = $child.GetAttribute("tag", "http://schemas.android.com/apk/res/android")
                    
                    $desc = "$indent<$tag> id=$id w=$w h=$h"
                    if ($grav) { $desc += " grav=$grav" }
                    if ($pad) { $desc += " pad=$pad" }
                    if ($tsize) { $desc += " tsize=$tsize" }
                    if ($tcol) { $desc += " tcol=$tcol" }
                    if ($src) { $desc += " src=$src" }
                    if ($bg) { $desc += " bg=$bg" }
                    if ($tagAttr) { $desc += " tag='$tagAttr'" }
                    
                    [void]$sb.AppendLine($desc)
                    Walk-Node $child ($depth + 1)
                }
            }
        }
        
        Walk-Node $root 1
    } catch {
        [void]$sb.AppendLine("Error parsing XML: $_")
    }
    [void]$sb.AppendLine("")
}

[System.IO.File]::WriteAllText($reportFile, $sb.ToString(), [System.Text.Encoding]::UTF8)
Write-Host "Audit saved to $reportFile"
