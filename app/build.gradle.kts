// スクリプト内の `java` は Gradle の拡張を指すので、完全修飾では書けない
import java.util.Properties

plugins {
    alias(libs.plugins.pa.android.application)
    alias(libs.plugins.pa.android.compose)
    alias(libs.plugins.pa.android.hilt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.licensee)
}

/**
 * 署名鍵の読み込み。
 *
 * keystore.properties があればアップロード鍵で署名し、無ければデバッグ鍵で署名する。
 */
val keystoreProperties = rootProject.file("keystore.properties").takeIf { it.exists() }?.let {
    Properties().apply { it.inputStream().use(::load) }
}

android {
    namespace = "com.patoolbox"

    defaultConfig {
        // 公開前に自分のドメインに合わせて変更する（applicationId は後から変えられない）
        applicationId = "com.patoolbox"
        versionCode = 10
        versionName = "0.10.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreProperties != null) {
            create("upload") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = if (keystoreProperties != null) {
                signingConfigs.getByName("upload")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

}

/**
 * MIT ライセンス公開と互換な依存ライセンスのみを機械的に許可する。
 * 許可リストに無いライセンスが混ざると `:app:licensee` が失敗する。
 */
licensee {
    allow("Apache-2.0")
    // protobuf-javalite（DataStore の推移依存）
    allow("BSD-3-Clause")

    // 実際に使用しているライセンスのみを列挙する（未使用の許可は警告になる）。
    // 追加可能な許容ライセンスの方針は THIRD_PARTY.md を参照。
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(project(":core:database"))

    implementation(project(":feature:home"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:spl"))
    implementation(project(":feature:calibration"))
    implementation(project(":feature:siggen"))
    implementation(project(":feature:rta"))
    implementation(project(":feature:tuner"))
    implementation(project(":feature:metronome"))
    implementation(project(":feature:calc"))
    implementation(project(":feature:reference"))
    implementation(project(":feature:measure"))
    implementation(project(":feature:analyzer"))
    implementation(project(":feature:stageplot"))
    implementation(project(":feature:wireless"))
    implementation(project(":feature:recorder"))
    implementation(project(":feature:business"))
    implementation(project(":feature:patch"))
    implementation(project(":feature:showtimer"))
    implementation(project(":feature:showrunner"))
    implementation(project(":feature:sfx"))
    implementation(project(":feature:job"))
    implementation(project(":feature:schedule"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.viewmodel.compose)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
