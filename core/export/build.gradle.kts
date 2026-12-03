plugins {
    alias(libs.plugins.pa.android.library)
    alias(libs.plugins.pa.android.hilt)
}

android {
    namespace = "com.patoolbox.core.export"
}

dependencies {
    api(project(":core:model"))
}

// PDF は Android 標準の android.graphics.pdf.PdfDocument で書く。
// コピーレフト（AGPL）を避け MIT 公開方針と整合させるため、Android 標準の PdfDocument を使用する（THIRD_PARTY.md 参照）。
