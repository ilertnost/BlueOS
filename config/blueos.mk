#
# BlueOS - main product config.
# Loaded via vendor/extra/product.mk, i.e. before LineageOS's own config.
# Note: redefining a property LineageOS already sets is a build error (duplicate sysprop)
# unless LineageOS marks it optional (?=); see patches/vendor/lineage.
#

# Set in vendor/blueos/vendorsetup.sh
BLUEOS_VERSION ?= 0.1

PRODUCT_PRODUCT_PROPERTIES += \
    ro.blueos.version=$(BLUEOS_VERSION)

# 0.9: «Обновление системы» (Settings → System) installs new BlueOS builds over the air, data kept: LineageOS'
# Updater (left out by patches/vendor/lineage: it offered official LineageOS builds) reads the list of BlueOS
# releases for this phone from the public repository, updates/<device>.json (scripts/make-update-json.py).
# init.lineage-updater.rc creates /data/lineageos_updates (required for Local Update and OTA downloads).
PRODUCT_PACKAGES += Updater
PRODUCT_COPY_FILES += \
    vendor/lineage/prebuilt/common/etc/init/init.lineage-updater.rc:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/init/init.lineage-updater.rc
PRODUCT_SYSTEM_EXT_PROPERTIES += \
    lineage.updater.uri=https://raw.githubusercontent.com/m89wppy/BlueOS/main/updates/{device}.json

# The sandboxed hotword process can read public model files from the system image.
PRODUCT_COPY_FILES += $(call find-copy-subdir-files,*,vendor/blueos/prebuilts/offline-speech/model,$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/blueos/speech-model)

# Version string in About phone / zip name: see vendorsetup.sh

# Resource overlays: LineageOS -> BlueOS strings (tools/rebrand.py), wallpapers, defaults
PRODUCT_PACKAGE_OVERLAYS += vendor/blueos/overlay
PRODUCT_ENFORCE_RRO_EXCLUDED_OVERLAYS += vendor/blueos/overlay

# Boot animations: the default light one through LineageOS' own hook, the dark one and the
# release marker from Android.bp.
TARGET_BOOTANIMATION := vendor/blueos/media/bootanimation/bootanimation.zip
PRODUCT_PACKAGES += \
    blueos_bootanimation_dark \
    blueos-release

# Everything below marked «optional» comes from the builder's own files (ASSETS.md): a public
# build has none of it and works without it — every copy takes only the files that are there.
# (Not Android.bp modules: a module with a missing source stops the whole build.)
blueos_copy = $(foreach f,$(notdir $(wildcard $(1)/$(2))),$(1)/$(f):$(TARGET_COPY_OUT_PRODUCT)/$(3)/$(f))

# Optional: the classic boot animations (tools/import-assets.py); bootanimation falls back to ours
PRODUCT_COPY_FILES += $(call blueos_copy,vendor/blueos/media/bootanimation,bootanimation-classic*.zip,media/blueos)

# Optional: sounds (tools/import-assets.py). Every file shows up in Settings > Sound pickers.
BLUEOS_AUDIO := vendor/blueos/media/audio
PRODUCT_COPY_FILES += \
    $(foreach d,notifications alarms ringtones ui,$(call blueos_copy,$(BLUEOS_AUDIO)/$(d),*.ogg,media/audio/$(d)))
# The default ringtone, notification and alarm stay LineageOS' own (the user, 2026-10-30);
# lock/unlock default to «Старт» (overlay SettingsProvider blueos_defaults.xml).

# Optional: the live characters (0.7): Spine models, voice lines, emotion SFX — one copy on /product,
# read by SystemUI (lock screen) and Launcher3 (widget) through vendor/blueos/libs/arona. Without a
# model the character is off everywhere (org.blueos.arona.Character.available).
BLUEOS_ARONA := vendor/blueos/media/arona
BLUEOS_PLANA := vendor/blueos/media/plana
PRODUCT_COPY_FILES += \
    $(call blueos_copy,$(BLUEOS_ARONA)/spine,arona_spr.*,media/blueos/spine/arona) \
    $(call blueos_copy,$(BLUEOS_ARONA)/voice,*.ogg,media/blueos/arona/voice) \
    $(call blueos_copy,$(BLUEOS_ARONA)/sfx,*.wav,media/blueos/arona/sfx) \
    $(call blueos_copy,$(BLUEOS_ARONA)/desk,arona_desk.*,media/blueos/spine/arona_desk) \
    $(call blueos_copy,$(BLUEOS_PLANA)/spine,NP0035_spr.*,media/blueos/spine/plana) \
    $(call blueos_copy,$(BLUEOS_PLANA)/voice,*.ogg,media/blueos/plana/voice)

# Original BlueOS mascot: approved Lockscreen Edition Spine 4.2 (not game assets).
# Shared offline from the existing product media location, not duplicated into each APK.
BLUEOS_BLUECHAN_SPINE := vendor/blueos/libs/arona/assets/bluechan
PRODUCT_COPY_FILES += $(foreach f,bluechan.skel bluechan.atlas bluechan.png,$(BLUEOS_BLUECHAN_SPINE)/$(f):$(TARGET_COPY_OUT_PRODUCT)/media/blueos/spine/bluechan/$(f))

# Original Blue-chan voice kit (offline; locale subdirectories match the shipped manifest).
BLUEOS_BLUECHAN_VOICE := vendor/blueos/media/bluechan/voice
PRODUCT_COPY_FILES += \
    $(call blueos_copy,$(BLUEOS_BLUECHAN_VOICE),manifest.json,media/blueos/bluechan/voice) \
    $(foreach d,ru en es zh ja ko hi,$(call blueos_copy,$(BLUEOS_BLUECHAN_VOICE)/$(d),*.ogg,media/blueos/bluechan/voice/$(d)))

# 0.9: the chibis' own sounds (pick up, hop, land; tools/make-chibi-sfx.py, ours). Their models and
# voices come from the user (Settings > «Файлы персонажа» → /data/misc/blueos/chibi).
PRODUCT_COPY_FILES += $(call blueos_copy,vendor/blueos/media/chibi/sfx,*.ogg,media/blueos/chibi/sfx)

# Optional: the gallery's built-in sticker for its photo widget
PRODUCT_COPY_FILES += $(call blueos_copy,vendor/blueos/media/stickers,*.png,media/blueos/stickers)

# System fonts: Settings > Display > Font (tools/make-fonts.py, fonts/Android.bp)
PRODUCT_PACKAGES += \
    MPLUSRounded1c-Regular.ttf \
    MPLUSRounded1c-Medium.ttf \
    MPLUSRounded1c-Bold.ttf \
    Nunito-VF.ttf \
    Comfortaa-VF.ttf \
    Manrope-VF.ttf \
    Outfit-VF.ttf \
    fonts_customization_mplusrounded1c.xml \
    fonts_customization_googlesansflex.xml \
    fonts_customization_nunito.xml \
    fonts_customization_comfortaa.xml \
    fonts_customization_manrope.xml \
    fonts_customization_rubik.xml
$(call inherit-product, external/google-fonts/rubik/fonts.mk)

# Runtime permissions granted by default (SystemUI: calendar for the lock screen card)
PRODUCT_COPY_FILES += \
    vendor/blueos/config/default-permissions-blueos.xml:$(TARGET_COPY_OUT_PRODUCT)/etc/default-permissions/default-permissions-blueos.xml

# SELinux: boot animation and font settings; 0.8.1: the characters' files the user adds on the phone
SYSTEM_EXT_PRIVATE_SEPOLICY_DIRS += vendor/blueos/sepolicy/private

# 0.8.1: adding the characters' files on the phone (Settings → «Файлы персонажа»): the folder they go to and the
# list of every optional file (names, sizes, sha256 — tools/list-assets.sh) the importer looks for
PRODUCT_COPY_FILES += \
    vendor/blueos/config/blueos.rc:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/init/blueos.rc \
    vendor/blueos/config/assets-files.txt:$(TARGET_COPY_OUT_PRODUCT)/etc/blueos/assets-files.txt

# Google Play / GMS (MindTheGapps, synced via .repo/local_manifests/gapps.xml)
$(call inherit-product-if-exists, vendor/gapps/arm64/arm64-vendor.mk)
