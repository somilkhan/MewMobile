package com.nuvio.app.features.plugins.cloudstream.ui

// Mew: English/Turkish copy of the CloudStream extension hub. Moved from the old
// fullCommonMain CloudStreamSettingsSection.kt so Home and Settings share it.

import com.nuvio.app.features.cloudstream.CloudStreamBulkInstallResult
import com.nuvio.app.features.cloudstream.CloudStreamPlatformSupport
import com.nuvio.app.features.cloudstream.CloudStreamPackageCheck
import com.nuvio.app.features.cloudstream.isCloudStreamPackageIntegrityFailure
import com.nuvio.app.features.plugins.cloudstream.CloudStreamCategory
import com.nuvio.app.features.plugins.cloudstream.CloudStreamPluginBlocker
import com.nuvio.app.features.plugins.cloudstream.CloudStreamPluginState
import com.nuvio.app.features.plugins.cloudstream.CloudStreamSort
import com.nuvio.app.features.plugins.cloudstream.CloudStreamStatusFilter
import com.nuvio.app.features.settings.AppLanguage

internal class CloudStreamHubCopy private constructor(
    private val turkish: Boolean,
) {
    val sectionTitle: String =
        if (turkish) "CloudStream / CS3" else "CloudStream / CS3"
    val repositoriesSectionTitle: String =
        if (turkish) "CS3 repositoryleri" else "CS3 repositories"
    val discoveredRepositoriesSectionTitle: String =
        if (turkish) "Bulunan repositoryler" else "Discovered repositories"
    val providersSectionTitle: String =
        if (turkish) "CS3 providerları" else "CS3 providers"
    val sectionDescription: String =
        if (turkish) {
            "Standart .cs3 paketleri indirilen üçüncü taraf kodudur. Android full sürümü bu paketleri CloudStream çalışma zamanı ile çalıştırabilir; iOS yalnızca uygulamaya derlenmiş uyumluluk adaptörlerini kullanabilir. Yalnızca güvendiğiniz depoları ve eklentileri kurun."
        } else {
            "Standard .cs3 packages are downloaded third-party code. Android full builds can run them with the embedded CloudStream runtime; iOS can only use compatibility adapters compiled into the app. Only install repositories and plugins you trust."
        }
    val autoUpdateTitle: String = if (turkish) "Kurulu eklentileri otomatik güncelle" else "Automatically update installed extensions"
    val autoUpdateDescription: String = if (turkish) {
        "Etkin olduğunda Mew, Ana Sayfa açılışında uyumlu yeni sürümleri denetler. Her etkin profil için denetim en fazla altı saatte bir yapılır."
    } else {
        "When enabled, Mew checks for newer compatible versions on Home startup, at most once every six hours per active profile."
    }
    val addonMetadataTitle: String =
        if (turkish) "CloudStream başlıklarında eklenti meta verisini kullan" else "Use add-on metadata for CloudStream titles"
    val addonMetadataDescription: String = if (turkish) {
        "Ad, afiş, logo ve özet meta eklentilerinizden veya TMDB'den gelir; oynatma ve bölümler CloudStream'de kalır."
    } else {
        "Shows names, artwork and plots from your meta add-ons or TMDB; playback and episodes stay on CloudStream."
    }
    fun addonMetadataSource(source: String): String =
        if (turkish) "Meta veri: $source" else "Metadata: $source"
    val hideNsfwTitle: String = if (turkish) "NSFW eklentileri gizle" else "Hide NSFW extensions"
    val hideNsfwDescription: String = if (turkish) {
        "Yetişkin (NSFW) içerik sunan eklentileri listelerden gizler ve kurulu olanları Ana Sayfa, arama ve kaynaklardan uzak tutar. Bu profil için kaydedilir."
    } else {
        "Hides extensions that offer adult (NSFW) content from lists, and keeps installed ones out of Home, search and streams. Saved for this profile."
    }
    fun hiddenByNsfwFilter(count: Int): String = if (turkish) {
        "$count eklenti NSFW filtresiyle gizlendi"
    } else {
        "$count hidden by NSFW filter"
    }
    val change: String = if (turkish) "Değiştir" else "Change"
    val repositoryOfflineFailure: String = if (turkish) {
        "Depoya ulaşılamadı. İnternet bağlantınızı ve adresi kontrol edip tekrar deneyin."
    } else {
        "Couldn't reach the repository. Check your connection and the URL, then try again."
    }
    val repositoryNotRepositoryFailure: String = if (turkish) {
        "Bu adres bir CloudStream deposu döndürmedi. repo.json bağlantısını veya kısa kodu kontrol edin."
    } else {
        "This address didn't return a CloudStream repository. Check the repo.json link or shortcode."
    }
    val working: String = if (turkish) "İşleniyor…" else "Working…"
    val securityWarningTitle: String =
        if (turkish) "Üçüncü taraf kod güvenlik uyarısı" else "Third-party code security warning"
    val securityWarningBody: String =
        if (turkish) {
            "Repository ve eklentiler Mew tarafından yönetilmez. Yalnızca güvendiğiniz kaynakları ekleyin. Paket denetlenmeden provider etkinleştirilemez."
        } else {
            "Repositories and plugins are not managed by Mew. Only add sources you trust. A provider cannot be enabled until its package is checked."
        }
    val acceptSecurityWarning: String =
        if (turkish) "Uyarıyı okudum ve kabul ediyorum" else "I have read and accept the warning"
    val addRepositoryTitle: String =
        if (turkish) "CloudStream repository ekle" else "Add CloudStream repository"
    val editRepositoryTitle: String =
        if (turkish) "Repository bağlantısını düzenle" else "Edit repository link"
    val repositoryLoading: String =
        if (turkish) "Repository okunuyor…" else "Reading repository..."
    val providerLoading: String =
        if (turkish) "Uzantı okunuyor…" else "Reading extension..."
    val applyRepositoryChange: String =
        if (turkish) "Değişikliği uygula" else "Apply changes"
    val addRepository: String =
        if (turkish) "Repository ekle" else "Add repository"
    val repositoryRefreshing: String =
        if (turkish) "Repository yenileniyor." else "Refreshing repository."
    val refreshingBadge: String =
        if (turkish) "Yenileniyor" else "Refreshing"
    val repositoryDiscoveryFailed: String =
        if (turkish) "Repository listesi yüklenemedi." else "Repository list could not be loaded."
    val installRepository: String =
        if (turkish) "Kur" else "Install"
    val editRepositoryContentDescription: String =
        if (turkish) "Repository düzenle" else "Edit repository"
    val refreshRepositoryContentDescription: String =
        if (turkish) "Repository yenile" else "Refresh repository"
    val removeRepositoryContentDescription: String =
        if (turkish) "Repository kaldır" else "Remove repository"
    val searchAndFilterTitle: String =
        if (turkish) "Eklenti ara ve filtrele" else "Search and filter plugins"
    val searchPlaceholder: String =
        if (turkish) "Eklenti, açıklama veya yazar ara" else "Search plugin, description, or author"
    val allLanguages: String =
        if (turkish) "Tüm diller" else "All languages"
    val allTypes: String =
        if (turkish) "Tüm türler" else "All types"
    val bulkInstallFailed: String =
        if (turkish) "Toplu kurulum tamamlanamadı." else "Bulk install could not be completed."
    val bulkInstalling: String =
        if (turkish) "Toplu kurulum yapılıyor…" else "Bulk install in progress..."
    val allInstalledAndActive: String =
        if (turkish) "Tümü kurulu ve aktif" else "Everything is installed and active"
    val noPluginsToInstall: String =
        if (turkish) "Kurulacak eklenti bulunamadı." else "No plugins to install."
    val emptyRepositoriesTitle: String =
        if (turkish) "Henüz repository yok" else "No repositories yet"
    val emptyRepositoriesBody: String =
        if (turkish) {
            "CloudStream eklentilerine göz atmak ve kurmak için yukarıdan bir repository URL'si ekleyin."
        } else {
            "Add a repository URL above to browse and install CloudStream extensions."
        }
    val emptyProvidersTitle: String =
        if (turkish) "Henüz eklenti yok" else "No extensions yet"
    val emptyProvidersBody: String =
        if (turkish) {
            "Bir repository ekleyip kurduğunuzda CloudStream eklentileri burada görünecek."
        } else {
            "Install a repository and its CloudStream extensions will appear here."
        }
    val noMatchingPluginsTitle: String =
        if (turkish) "Aramanızla eşleşen eklenti yok" else "No extensions match your search"
    val noMatchingPluginsBody: String =
        if (turkish) {
            "Farklı bir arama terimi deneyin veya filtreleri temizleyin."
        } else {
            "Try a different search term or clear the filters."
        }
    val clearSearchAndFilters: String =
        if (turkish) "Aramayı ve filtreleri temizle" else "Clear search and filters"
    val providerNotAvailableTitle: String =
        if (turkish) "Eklenti kullanılamıyor" else "Extension not available"
    val providerNotAvailableBody: String =
        if (turkish) {
            "Bu eklenti artık kurulu değil veya kaldırıldı."
        } else {
            "This extension is no longer installed or was removed."
        }
    val packageIntegrityFailure: String =
        if (turkish) {
            "Kurulu dosya değişmiş veya bozulmuş. Yeniden indirmek için Yeniden kur'a dokunun."
        } else {
            "The installed file was changed or damaged. Tap Reinstall to download it again."
        }
    val downloadIntegrityFailure: String =
        if (turkish) {
            "İndirilen dosya repository'nin bildirdiği sağlama ile eşleşmedi. Daha sonra tekrar deneyin."
        } else {
            "The downloaded file didn't match the checksum the repository lists. Try again later."
        }
    val repositoryBuildChanged: String =
        if (turkish) "Doğrulandı · repository'de daha yeni bir derleme var" else "Verified · newer build in repository"
    val repositoryBuildChangedDescription: String =
        if (turkish) {
            "Repository bu sürümü yeniden derledi. Kurulu dosya çalışmaya devam eder; yeni derlemeyi almak için Yeniden kur."
        } else {
            "The repository rebuilt this version. Your installed file keeps working; Reinstall to get the new build."
        }
    fun packageCheck(check: CloudStreamPackageCheck): String = when (check) {
        CloudStreamPackageCheck.NotInstalled -> notInstalledValue
        CloudStreamPackageCheck.IntegrityFailed -> if (turkish) "Kurulu dosya eşleşmiyor" else "Installed file doesn't match"
        CloudStreamPackageCheck.Unverified -> hashUnverified
        CloudStreamPackageCheck.RepositoryBuildChanged -> repositoryBuildChanged
        CloudStreamPackageCheck.HashVerified -> sha256Verified
        CloudStreamPackageCheck.Checked -> packageChecked
    }
    val repositoryNotAvailableTitle: String =
        if (turkish) "Repository kullanılamıyor" else "Repository not available"
    val repositoryNotAvailableBody: String =
        if (turkish) {
            "Bu repository artık ekli değil."
        } else {
            "This repository is no longer added."
        }
    val backToCloudStream: String =
        if (turkish) "CloudStream'e dön" else "Back to CloudStream"
    fun backToRepository(name: String?): String = when {
        name == null -> if (turkish) "Repository'e dön" else "Back to repository"
        turkish -> "$name deposuna dön"
        else -> "Back to $name"
    }
    val emptyRepositoryPluginsTitle: String =
        if (turkish) "Bu repository'de henüz eklenti yok" else "No extensions in this repository yet"
    val emptyRepositoryPluginsBody: String =
        if (turkish) {
            "Bu repository'den gelen eklentiler burada görünecek."
        } else {
            "Extensions from this repository will appear here."
        }
    val managementMenuTitle: String =
        if (turkish) "Repository yönetimi" else "Repository management"
    val discoverRepositories: String =
        if (turkish) "Repository bul" else "Discover repositories"
    val refreshAllRepositories: String =
        if (turkish) "Tüm repositoryleri yenile" else "Refresh all repositories"
    val updateAllPlugins: String =
        if (turkish) "Tüm eklentileri güncelle" else "Update all plugins"
    val updateCheckStarted: String =
        if (turkish) "Eklenti güncellemeleri denetleniyor" else "Checking for extension updates"
    val updateCheckInProgress: String =
        if (turkish) "Güncelleme denetimi zaten sürüyor" else "Update check already in progress"
    val repositoryErrorTitle: String =
        if (turkish) "Repository hatası" else "Repository error"
    val retry: String =
        if (turkish) "Yeniden dene" else "Retry"
    val details: String =
        if (turkish) "Ayrıntılar" else "Details"
    val copyRepositoryLink: String =
        if (turkish) "Bağlantıyı kopyala" else "Copy link"
    val repositoryLinkCopied: String =
        if (turkish) "Repository bağlantısı kopyalandı." else "Repository link copied."
    val removeInstalledPlugins: String =
        if (turkish) "Kurulu eklentileri kaldır" else "Remove installed plugins"
    val discoveryOnlyWhenAdding: String =
        if (turkish) "Keşif girişi yalnızca repository eklerken desteklenir." else "Discovery input is only supported when adding a repository."


    fun repositoryPluginCount(count: Int): String =
        if (turkish) "$count eklenti" else "$count extensions"

    fun fileSize(bytes: Long): String =
        // >= 999_500 renders as "1.0 MB" because the KB branch rounds to the
        // nearest thousand: 999_500..999_999 would otherwise display "1000 KB".
        if (bytes >= 999_500L) {
            val tenths = (bytes + 50_000) / 100_000
            "${tenths / 10}.${tenths % 10} MB"
        } else {
            "${(bytes + 500) / 1_000} KB"
        }

    val unknownAuthor: String =
        if (turkish) "Yazar belirtilmemiş" else "Author not specified"
    val noDescription: String =
        if (turkish) "Açıklama yok." else "No description."
    val sha256Verified: String =
        if (turkish) "SHA-256 doğrulandı" else "SHA-256 verified"
    val hashUnverified: String =
        if (turkish) "Hash doğrulanmadı" else "Hash unverified"
    val packageChecked: String =
        if (turkish) "Paket denetlendi" else "Package checked"
    val packageUnchecked: String =
        if (turkish) "Paket denetlenmedi" else "Package unchecked"
    val androidAndIosCompatible: String =
        if (turkish) "Android + iOS uyumlu" else "Android + iOS compatible"
    val androidCompatible: String =
        if (turkish) "Android uyumlu" else "Android compatible"
    val runtimeIncompatible: String =
        if (turkish) "Runtime uyumsuz" else "Runtime incompatible"
    val statusDown: String =
        if (turkish) "Kapalı" else "Down"
    val statusSlow: String =
        if (turkish) "Yavaş" else "Slow"
    val statusBetaOnly: String =
        if (turkish) "Yalnızca beta" else "Beta only"
    val downloading: String =
        if (turkish) "İndiriliyor…" else "Downloading..."
    val update: String =
        if (turkish) "Güncelle" else "Update"
    val reinstall: String =
        if (turkish) "Yeniden kur" else "Reinstall"
    val install: String =
        if (turkish) "Kur" else "Install"
    val remove: String =
        if (turkish) "Kaldır" else "Remove"
    val cancel: String =
        if (turkish) "Vazgeç" else "Cancel"
    val notInstalledReason: String =
        if (turkish) {
            "Bu eklentiyi etkinleştirmeden veya sabitlemeden önce kurun."
        } else {
            "Install this plugin before enabling or pinning it."
        }
    val unverifiedReason: String =
        if (turkish) "Bu eklenti henüz doğrulanmadı." else "This plugin is not verified yet."
    val pinSource: String =
        if (turkish) "Kaynağı sabitle" else "Pin source"
    val unpinSource: String =
        if (turkish) "Kaynak sabitlemesini kaldır" else "Unpin source"
    val acceptSecurityWarningFailure: String =
        if (turkish) "Üçüncü taraf eklenti güvenlik uyarısını kabul edin." else "Accept the third-party plugin security warning."
    val pluginNotFoundFailure: String =
        if (turkish) "Eklenti bulunamadı." else "Plugin was not found."
    val pluginDownFailure: String =
        if (turkish) "Bu eklenti şu anda kapalı görünüyor." else "This plugin appears to be down."
    val packageEnableFailure: String =
        if (turkish) {
            "Paket kuruldu ama doğrulama/uyumluluk şartları nedeniyle aktif edilemedi."
        } else {
            "The package was installed, but could not be enabled because verification or compatibility checks failed."
        }

    fun repositoryCount(count: Int): String =
        if (turkish) "$count repository" else "$count repositories"

    fun installedCount(count: Int): String =
        if (turkish) "$count kurulu" else "$count installed"

    fun enabledCount(count: Int): String =
        if (turkish) "$count etkin" else "$count enabled"

    fun disabledCount(count: Int): String =
        if (turkish) "$count devre dışı" else "$count disabled"

    fun notDownloadedCount(count: Int): String =
        if (turkish) "$count indirilmedi" else "$count not downloaded"

    fun repositoryActionsContentDescription(name: String): String =
        if (turkish) "$name için repository işlemleri" else "Repository actions for $name"

    fun removeInstalledPluginsConfirmBody(name: String): String =
        if (turkish) {
            "$name repositorysindeki kurulu eklentiler kaldırılsın mı? Kurulu paketler silinecek; repository kaydı kalır."
        } else {
            "Remove installed plugins from $name? Installed packages will be deleted; the repository entry stays."
        }

    fun installedPluginsRemoved(name: String): String =
        if (turkish) "$name için kurulu eklentiler kaldırıldı." else "Installed plugins removed for $name."

    fun runnableProviderCount(count: Int): String =
        if (turkish) "$count çalışabilir provider" else "$count runnable providers"

    fun repositoryAdded(name: String): String =
        if (turkish) "$name eklendi." else "$name added."

    fun repositoryAlreadyAdded(): String =
        if (turkish) "Bu repository zaten eklendi." else "This repository is already added."

    fun repositoriesDiscovered(count: Int): String =
        if (turkish) "$count repository bulundu." else "Found $count repositories."

    fun installAndEnableAll(count: Int): String =
        if (turkish) "Tümünü kur ve aktif et ($count)" else "Install and enable all ($count)"

    fun enabledPluginCount(count: Int): String =
        if (turkish) "$count eklenti aktif edildi" else "$count plugins enabled"

    fun installedOrUpdatedCount(count: Int): String =
        if (turkish) ", $count paket kuruldu/güncellendi" else ", $count packages installed/updated"

    fun pendingOperationCount(count: Int): String =
        if (turkish) ", $count işlem zaten sürüyor" else ", $count operations already in progress"

    fun skippedFailureCount(count: Int, pluginName: String, message: String): String =
        if (turkish) {
            ". $count eklenti atlandı: $pluginName - $message"
        } else {
            ". $count plugins skipped: $pluginName - $message"
        }

    fun noPluginEnabled(pluginName: String, message: String): String =
        if (turkish) {
            "Hiçbir eklenti aktif edilemedi: $pluginName - $message"
        } else {
            "No plugins could be enabled: $pluginName - $message"
        }

    fun onlyPendingOperations(count: Int): String =
        if (turkish) "$count işlem zaten sürüyor." else "$count operations are already in progress."

    fun currentVersion(version: Int): String =
        if (turkish) "Güncel v$version" else "Current v$version"

    fun installedVersion(version: Int): String =
        if (turkish) "Kurulu v$version" else "Installed v$version"

    fun compatibilityReason(platformSupport: CloudStreamPlatformSupport): String =
        when (platformSupport) {
            CloudStreamPlatformSupport.AndroidAndIos -> {
                if (turkish) {
                    "Bu provider, Mew içine derlenmiş incelenmiş çapraz platform adaptörü kullanır."
                } else {
                    "This provider has a reviewed cross-platform adapter compiled into Mew."
                }
            }
            CloudStreamPlatformSupport.AndroidOnly -> {
                if (turkish) {
                    "Android full sürümü bu standart CloudStream .cs3 paketini gömülü CloudStream çalışma zamanı ile çalıştırır."
                } else {
                    "Android full builds execute this standard CloudStream .cs3 package with the embedded CloudStream runtime."
                }
            }
            CloudStreamPlatformSupport.Unsupported -> {
                if (turkish) {
                    "Bu standart .cs3 paketi Android DEX kodu içerir ve iOS üzerinde çalışamaz."
                } else {
                    "This standard .cs3 package contains Android DEX code, which cannot run on iOS."
                }
            }
        }

    fun pluginInstalled(name: String): String =
        if (turkish) "$name paketi denetlendi ve kuruldu." else "$name package was checked and installed."

    fun repositoryRemoved(name: String): String =
        if (turkish) "$name repositoryu kaldırıldı." else "$name repository removed."

    fun removeRepositoryConfirmBody(name: String): String =
        if (turkish) {
            "$name repositoryu kaldırılsın mı? Eklentileri ve kurulu paketleri de kaldırılacak."
        } else {
            "Remove the $name repository? Its plugins and their installed packages will also be removed."
        }

    fun removePluginConfirmBody(name: String): String =
        if (turkish) {
            "$name kaldırılsın mı? Kurulu paket silinecek; repository kaydı kalır ve yeniden kurabilirsiniz."
        } else {
            "Remove $name? The installed package will be deleted; the repository entry stays and you can install it again."
        }

    fun pluginRemoved(name: String): String =
        if (turkish) "$name kaldırıldı." else "$name removed."

    fun sourcePinned(name: String): String =
        if (turkish) "$name sabitlendi." else "$name pinned."

    fun sourceUnpinned(name: String): String =
        if (turkish) "$name sabitlemesi kaldırıldı." else "$name unpinned."

    fun pluginEnabledToast(name: String): String =
        if (turkish) "$name etkinleştirildi." else "$name enabled."

    fun pluginDisabledToast(name: String): String =
        if (turkish) "$name devre dışı bırakıldı." else "$name disabled."


    // ---- Hub (Mew redesign) ----------------------------------------------------

    private fun t(en: String, tr: String): String = if (turkish) tr else en

    val sheetTitle: String get() = t("Browse source", "Kaynağa göz at")
    val settingsTitle: String get() = t("CloudStream extensions", "CloudStream uzantıları")
    fun activeSubtitle(name: String): String = t("Active · $name", "Aktif · $name")
    val allExtensions: String get() = t("All extensions", "Tüm uzantılar")
    fun allExtensionsSubtitle(count: Int): String =
        t("Mix shelves from $count extensions", "$count uzantının raflarını birlikte göster")
    val tabHome: String get() = t("Home source", "Ana sayfa")
    val tabExtensions: String get() = t("Extensions", "Uzantılar")
    val tabRepositories: String get() = t("Repositories", "Repository'ler")
    val tuneContentDescription: String get() = t("Filters and advanced options", "Filtreler ve gelişmiş seçenekler")
    val close: String get() = t("Close", "Kapat")
    val back: String get() = t("Back", "Geri")
    val allCategory: String get() = t("All", "Tümü")

    fun category(category: CloudStreamCategory): String = when (category) {
        CloudStreamCategory.Movies -> t("Movies", "Filmler")
        CloudStreamCategory.Series -> t("TV shows", "Diziler")
        CloudStreamCategory.Anime -> t("Anime", "Anime")
        CloudStreamCategory.AsianDrama -> t("Asian drama", "Asya dizileri")
        CloudStreamCategory.Cartoons -> t("Cartoons", "Çizgi film")
        CloudStreamCategory.Documentaries -> t("Documentaries", "Belgeseller")
        CloudStreamCategory.Live -> t("Live", "Canlı")
        CloudStreamCategory.Music -> t("Music", "Müzik")
        CloudStreamCategory.Torrents -> t("Torrents", "Torrent")
        CloudStreamCategory.Nsfw -> "18+"
        CloudStreamCategory.Other -> t("Other", "Diğer")
    }

    fun statusFilter(filter: CloudStreamStatusFilter): String = when (filter) {
        CloudStreamStatusFilter.All -> t("All", "Tümü")
        CloudStreamStatusFilter.Installed -> t("Installed", "Kurulu")
        CloudStreamStatusFilter.Enabled -> t("Enabled", "Etkin")
        CloudStreamStatusFilter.Updates -> t("Updates", "Güncellemeler")
        CloudStreamStatusFilter.Errors -> t("Problems", "Sorunlar")
        CloudStreamStatusFilter.Available -> t("Not installed", "Kurulu değil")
    }

    fun sort(sort: CloudStreamSort): String = when (sort) {
        CloudStreamSort.Recommended -> t("Recommended", "Önerilen")
        CloudStreamSort.Name -> t("Name", "Ada göre")
        CloudStreamSort.RecentlyInstalled -> t("Recently installed", "Son kurulanlar")
    }

    fun pluginState(state: CloudStreamPluginState): String = when (state) {
        CloudStreamPluginState.Installing -> t("Installing…", "Kuruluyor…")
        CloudStreamPluginState.Error -> t("Needs attention", "İlgilenilmeli")
        CloudStreamPluginState.UpdateAvailable -> t("Update available", "Güncelleme var")
        CloudStreamPluginState.Unverified -> t("Not verified", "Doğrulanmadı")
        CloudStreamPluginState.Unavailable -> t("Down", "Kapalı")
        CloudStreamPluginState.Incompatible -> t("Not supported", "Desteklenmiyor")
        CloudStreamPluginState.Enabled -> t("On", "Açık")
        CloudStreamPluginState.Disabled -> t("Off", "Devre dışı")
        CloudStreamPluginState.NotInstalled -> t("Not installed", "Kurulu değil")
    }

    fun blocker(blocker: CloudStreamPluginBlocker): String = when (blocker) {
        CloudStreamPluginBlocker.SecurityWarning -> acceptSecurityWarningFailure
        CloudStreamPluginBlocker.NotInstalled -> notInstalledReason
        CloudStreamPluginBlocker.Unverified -> unverifiedReason
        CloudStreamPluginBlocker.Down -> pluginDownFailure
        CloudStreamPluginBlocker.Incompatible -> t("This extension can't run on this device.", "Bu uzantı bu cihazda çalışamaz.")
    }

    // Rows sit under their repository header, so the subtitle carries only the state.
    val homeSourceActive: String get() = t("Active on Home", "Ana sayfada aktif")
    val homeSourceTap: String get() = t("Tap to show on Home", "Ana sayfada göstermek için dokunun")
    val homeSourceDisabled: String get() = t("Off · Tap to turn on", "Kapalı · Açmak için dokunun")
    val homeSourceBlocked: String get() = t("Can't run · Tap for details", "Çalışamıyor · Ayrıntılar için dokunun")
    val showingAll: String get() = t("Home now shows all extensions", "Ana sayfa artık tüm uzantıları gösteriyor")
    fun showingProvider(name: String): String = t("Home now shows $name", "Ana sayfa artık $name gösteriyor")
    fun groupHeader(name: String, count: Int): String = "$name ($count)"
    fun toggleContentDescription(name: String): String = t("$name enabled", "$name etkin")
    val searchExtensions: String get() = t("Search extensions", "Uzantı ara")

    val onboardingTitle: String get() = t("Add your first extensions", "İlk uzantılarınızı ekleyin")
    val repositoryExplainer: String get() = t(
        "A repository is a list of extensions published by a developer. Add one by link or short code, then install the extensions you want.",
        "Repository, bir geliştiricinin yayınladığı uzantı listesidir. Bağlantı veya kısa kodla ekleyin, sonra istediğiniz uzantıları kurun.",
    )
    val findRepositories: String get() = t("Find repositories", "Repository bul")
    val findingRepositories: String get() = t("Looking for repositories…", "Repository'ler aranıyor…")
    val noInstalledTitle: String get() = t("No extensions installed yet", "Henüz kurulu uzantı yok")
    fun noInstalledBody(count: Int): String = t(
        "$count extensions are available in your repositories. Install one to use it on Home.",
        "Repository'lerinizde $count uzantı mevcut. Ana sayfada kullanmak için birini kurun.",
    )
    val browseExtensions: String get() = t("Browse extensions", "Uzantılara göz at")
    val manage: String get() = t("Manage", "Yönet")

    fun updatesBanner(count: Int): String = t(
        if (count == 1) "1 update available" else "$count updates available",
        "$count güncelleme mevcut",
    )
    fun updateAll(count: Int): String = t("Update all ($count)", "Tümünü güncelle ($count)")
    val updatingAll: String get() = t("Updating…", "Güncelleniyor…")
    fun updatesFinished(updated: Int, failed: Int): String = when {
        failed == 0 -> t("$updated extensions updated.", "$updated uzantı güncellendi.")
        else -> t("$updated updated, $failed failed.", "$updated güncellendi, $failed başarısız.")
    }
    fun problemsBanner(count: Int): String = t(
        if (count == 1) "1 extension needs attention" else "$count extensions need attention",
        "$count uzantı ilgilenilmeli",
    )
    val show: String get() = t("Show", "Göster")
    fun retrySucceeded(name: String): String = t("$name is working again.", "$name yeniden çalışıyor.")
    fun pluginReinstalled(name: String): String = t("$name reinstalled.", "$name yeniden kuruldu.")
    fun pluginUpdated(name: String): String = t("$name updated.", "$name güncellendi.")
    val undo: String get() = t("Undo", "Geri al")
    fun restoring(name: String): String = t("Restoring $name…", "$name geri yükleniyor…")
    fun restored(name: String): String = t("$name restored.", "$name geri yüklendi.")
    fun restoreFailed(name: String, reason: String): String = t("Could not restore $name: $reason", "$name geri yüklenemedi: $reason")

    val versionLabel: String get() = t("Available version", "Mevcut sürüm")
    val installedVersionLabel: String get() = t("Installed version", "Kurulu sürüm")
    val fileSizeLabel: String get() = t("File size", "Dosya boyutu")
    val apiVersionLabel: String get() = t("API version", "API sürümü")
    val languageLabel: String get() = t("Language", "Dil")
    val contentLabel: String get() = t("Content", "İçerik")
    val authorsLabel: String get() = t("Authors", "Yazarlar")
    val repositoryLabel: String get() = t("Repository", "Repository")
    val statusLabel: String get() = t("Publisher status", "Yayıncı durumu")
    val packageLabel: String get() = t("Package check", "Paket denetimi")
    val compatibilityLabel: String get() = t("Compatibility", "Uyumluluk")
    val statusOk: String get() = t("OK", "Normal")
    val statusUnknown: String get() = t("Unknown", "Bilinmiyor")
    val notInstalledValue: String get() = t("Not installed", "Kurulu değil")
    val useOnHome: String get() = t("Show on Home", "Ana sayfada göster")
    val activeOnHome: String get() = t("Active on Home", "Ana sayfada aktif")
    val enabledLabel: String get() = t("Enabled", "Etkin")
    val enabledDescription: String get() = t(
        "Use this extension for Home shelves, search and streams.",
        "Bu uzantıyı ana sayfa, arama ve akışlar için kullan.",
    )
    val pinLabel: String get() = t("Pin in stream results", "Akış sonuçlarında sabitle")
    val pinDescription: String get() = t(
        "Pinned sources are listed first when you pick a stream.",
        "Sabitlenen kaynaklar akış seçerken önce listelenir.",
    )
    val pinned: String get() = t("Pinned", "Sabit")
    val openRepository: String get() = t("Open repository", "Repository'yi aç")
    val problemTitle: String get() = t("What went wrong", "Ne ters gitti")
    val openInSettings: String get() = t("Open in Settings", "Ayarlarda aç")

    val advancedTitle: String get() = t("Filters & advanced", "Filtreler ve gelişmiş")
    val sortTitle: String get() = t("Sort extensions", "Uzantıları sırala")
    val languagesTitle: String get() = t("Languages", "Diller")
    val technicalDetails: String get() = t("Show technical details", "Teknik ayrıntıları göster")
    val technicalDetailsDescription: String get() = t(
        "Version, API level and size on every extension row.",
        "Her uzantı satırında sürüm, API seviyesi ve boyut.",
    )
    val checkUpdatesNow: String get() = t("Check for updates now", "Güncellemeleri şimdi denetle")
    val resetHomeSource: String get() = t("Show all extensions on Home", "Ana sayfada tüm uzantıları göster")
    val maintenanceTitle: String get() = t("Maintenance", "Bakım")
    val refreshingRepositories: String get() = t("Refreshing repositories.", "Repository'ler yenileniyor.")

    val repositoryInputPlaceholder: String get() = t("Repository link or short code", "Repository bağlantısı veya kısa kod")
    val inputHintBlank: String get() = t(
        "Paste a repository link (…/repo.json) or a short code. Type MegaRepo to browse community repositories.",
        "Bir repository bağlantısı (…/repo.json) veya kısa kod yapıştırın. Topluluk repository'lerine göz atmak için MegaRepo yazın.",
    )
    val inputHintDiscovery: String get() = t(
        "Loads the community list of repositories so you can pick from it.",
        "Topluluk repository listesini yükler, aralarından seçim yapabilirsiniz.",
    )
    val inputHintShortCode: String get() = t("Short code: Mew will look up the full link.", "Kısa kod: Mew tam bağlantıyı bulacak.")
    val inputHintUrl: String get() = t("Repository link", "Repository bağlantısı")
    val inputHintInvalid: String get() = t("Links can't contain spaces.", "Bağlantılar boşluk içeremez.")
    val paste: String get() = t("Paste", "Yapıştır")
    val clear: String get() = t("Clear", "Temizle")
    fun repositorySubtitle(total: Int, enabled: Int): String =
        t("$total extensions · $enabled on", "$total uzantı · $enabled açık")
    val discoveredHint: String get() = t(
        "Community repositories. Add one to see its extensions.",
        "Topluluk repository'leri. Uzantılarını görmek için birini ekleyin.",
    )
    val adding: String get() = t("Adding…", "Ekleniyor…")
    val add: String get() = t("Add", "Ekle")
    val acceptAndContinue: String get() = t("Accept and continue", "Kabul et ve devam et")
    val settingsLink: String get() = t("Settings", "Ayarlar")

    val fabCaption: String get() = t("Home source", "Ana sayfa kaynağı")
    val fabSetup: String get() = t("Add extensions", "Uzantı ekle")
    fun fabContentDescription(label: String): String = t(
        "CloudStream extensions. Home source: $label",
        "CloudStream uzantıları. Ana sayfa kaynağı: $label",
    )
    val fabSetupContentDescription: String get() = t(
        "CloudStream extensions. No extensions installed yet",
        "CloudStream uzantıları. Henüz kurulu uzantı yok",
    )
    val fabClickLabel: String get() = t("Choose Home source", "Ana sayfa kaynağını seç")
    val delisted: String get() = t("No longer listed", "Artık listelenmiyor")
    val delistedDescription: String get() = t(
        "Its repository no longer lists this extension. It keeps working but will not get updates.",
        "Deposu bu uzantıyı artık listelemiyor. Çalışmaya devam eder ancak güncelleme almaz.",
    )
    val unknownError: String get() = t("Unknown error", "Bilinmeyen hata")
    fun installing(count: Int): String = t("Installing $count…", "$count kuruluyor…")


    companion object {
        fun forLanguage(language: AppLanguage): CloudStreamHubCopy =
            CloudStreamHubCopy(turkish = language == AppLanguage.TURKISH)
    }
}

internal fun String.localizedCloudStreamRepositoryFailure(copy: CloudStreamHubCopy): String =
    when (com.nuvio.app.features.plugins.cloudstream.cloudStreamRepositoryFailureKind(this)) {
        com.nuvio.app.features.plugins.cloudstream.CloudStreamRepositoryFailureKind.Offline -> copy.repositoryOfflineFailure
        com.nuvio.app.features.plugins.cloudstream.CloudStreamRepositoryFailureKind.NotARepository -> copy.repositoryNotRepositoryFailure
        com.nuvio.app.features.plugins.cloudstream.CloudStreamRepositoryFailureKind.Other -> localizedCloudStreamFailure(copy)
    }

internal fun String.localizedCloudStreamFailure(copy: CloudStreamHubCopy): String =
    if (isCloudStreamPackageIntegrityFailure(this)) {
        // Load-time check of the installed file vs. a download that did not match the listing.
        if ("no longer matches" in lowercase()) copy.packageIntegrityFailure else copy.downloadIntegrityFailure
    } else when (this) {
        "Accept the third-party plugin security warning before installation",
        "Accept the third-party plugin security warning.",
        "Üçüncü taraf eklenti güvenlik uyarısını kabul edin." -> copy.acceptSecurityWarningFailure
        "CloudStream plugin was not found",
        "Plugin was not found.",
        "Eklenti bulunamadı." -> copy.pluginNotFoundFailure
        "This CloudStream plugin is marked as down",
        "This plugin appears to be down.",
        "Bu eklenti şu anda kapalı görünüyor." -> copy.pluginDownFailure
        "The package was installed, but could not be enabled because verification or compatibility checks failed.",
        "Paket kuruldu ama doğrulama/uyumluluk şartları nedeniyle aktif edilemedi." -> copy.packageEnableFailure
        else -> this
    }

internal fun CloudStreamBulkInstallResult.toUserMessage(copy: CloudStreamHubCopy): String {
    if (requestedCount == 0) return copy.noPluginsToInstall
    val enabledText = copy.enabledPluginCount(enabledCount)
    val installText = if (installedCount > 0) copy.installedOrUpdatedCount(installedCount) else ""
    val skippedText = if (skippedCount > 0) copy.pendingOperationCount(skippedCount) else ""
    val failureText = failures.firstOrNull()?.let { first ->
        copy.skippedFailureCount(failures.size, first.pluginName, first.message.localizedCloudStreamFailure(copy))
    }.orEmpty()
    return when {
        enabledCount > 0 -> "$enabledText$installText$skippedText$failureText."
        failures.isNotEmpty() -> {
            val first = failures.first()
            copy.noPluginEnabled(first.pluginName, first.message.localizedCloudStreamFailure(copy))
        }
        skippedCount > 0 -> copy.onlyPendingOperations(skippedCount)
        else -> copy.noPluginsToInstall
    }
}

