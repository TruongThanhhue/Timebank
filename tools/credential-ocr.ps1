# Only normalized PNG from the local renderer arrives on stdin. Output is coordinates only.
$ErrorActionPreference = 'Stop'
try {
    Add-Type -AssemblyName System.Runtime.WindowsRuntime
    $null = [Windows.Media.Ocr.OcrEngine,Windows.Foundation,ContentType=WindowsRuntime]
    $null = [Windows.Graphics.Imaging.BitmapDecoder,Windows.Foundation,ContentType=WindowsRuntime]
    $null = [Windows.Storage.Streams.InMemoryRandomAccessStream,Windows.Foundation,ContentType=WindowsRuntime]
    $asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() |
        Where-Object { $_.Name -eq 'AsTask' -and $_.IsGenericMethod -and $_.GetGenericArguments().Count -eq 1 -and $_.GetParameters().Count -eq 1 } |
        Select-Object -First 1
    function Wait-OcrResult($operation, [Type]$type) {
        $job = $asTask.MakeGenericMethod($type).Invoke($null, @($operation))
        return $job.GetAwaiter().GetResult()
    }
    $engine = [Windows.Media.Ocr.OcrEngine]::TryCreateFromUserProfileLanguages()
    if (!$engine) { exit 2 }
    $memory = [Windows.Storage.Streams.InMemoryRandomAccessStream]::new()
    $stream = [System.IO.WindowsRuntimeStreamExtensions]::AsStreamForWrite($memory)
    [Console]::OpenStandardInput().CopyTo($stream)
    $stream.Flush()
    $memory.Seek(0)
    $decoder = Wait-OcrResult ([Windows.Graphics.Imaging.BitmapDecoder]::CreateAsync($memory)) ([Windows.Graphics.Imaging.BitmapDecoder])
    $bitmap = Wait-OcrResult ($decoder.GetSoftwareBitmapAsync()) ([Windows.Graphics.Imaging.SoftwareBitmap])
    $result = Wait-OcrResult ($engine.RecognizeAsync($bitmap)) ([Windows.Media.Ocr.OcrResult])
    $count = 0
    foreach ($line in $result.Lines) {
        if (++$count -gt 128) { break }
        $plain = $line.Text.Normalize([Text.NormalizationForm]::FormD) -replace '\p{Mn}','' -replace '[\u0111\u0110]','d'
        if ($plain -notmatch '[0-9@]|https?[:/]|www\.|address|birth|serial|signature|email|passport|telephone|phone|ho ten|dia chi|ngay sinh|chu ky|so hieu|ma tra cuu') { continue }
        $x = $y = 2000
        $right = $bottom = 0
        foreach ($word in $line.Words) {
            $box = $word.BoundingRect
            $x = [Math]::Min([double]$x, [Math]::Floor($box.X))
            $y = [Math]::Min([double]$y, [Math]::Floor($box.Y))
            $right = [Math]::Max([double]$right, [Math]::Ceiling($box.X + $box.Width))
            $bottom = [Math]::Max([double]$bottom, [Math]::Ceiling($box.Y + $box.Height))
        }
        if ($right -gt $x) { [Console]::WriteLine("$x $y $right $bottom") }
    }
    $bitmap.Dispose()
    $stream.Dispose()
    $memory.Dispose()
    exit 0
} catch {
    # Never print recognized data to application logs.
    exit 1
}
