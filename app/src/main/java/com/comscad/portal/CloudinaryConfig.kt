package com.comscad.portal

/**
 * Cloudinary configuration for free file uploads (PDFs, docs, images, zips).
 * 100% free with NO credit card required (25 GB free storage & bandwidth).
 *
 * To get your Cloud Name and Upload Preset (takes 1 minute):
 * 1. Sign up for free at https://cloudinary.com/users/register_free
 * 2. In your Cloudinary Dashboard, copy your "Cloud name".
 * 3. Go to Settings (gear icon ⚙) ▸ "Upload presets" (under Upload settings).
 *    Click "Add upload preset":
 *      - Upload preset name: e.g. comscad_uploads (or use the default)
 *      - Signing Mode: Unsigned (important: must be Unsigned)
 *    Click Save.
 * 4. Paste both values below.
 */
object CloudinaryConfig {
    const val CLOUD_NAME = "osuleykt"
    const val UPLOAD_PRESET = "ComsCAD"

    val isConfigured: Boolean
        get() = CLOUD_NAME.isNotBlank() &&
            CLOUD_NAME != "osuleykt" &&
            UPLOAD_PRESET.isNotBlank()
}
