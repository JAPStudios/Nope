package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

object AstralArchiveLinks {
    const val SPEC_DOC_ID = "1a6ne_m3EYDw2AErIIhw6iQLeizE67x1iZ1XCNJkNPB4"
    const val DRIVE_FOLDER_ID = "1B_Q-6FTzsZslTaNzdoNUqcwwaFPEMe24"
    const val SPEC_DOC_URL = "https://docs.google.com/document/d/$SPEC_DOC_ID"
    const val DRIVE_FOLDER_URL = "https://drive.google.com/drive/folders/$DRIVE_FOLDER_ID"
    const val PHOTOS_ALBUM_URL = "https://photos.app.goo.gl/rudM6SAN7HmvcFGaA"
    const val GITHUB_REPO_URL = "https://github.com/JAPStudios/AstralSync"

    const val SCOPE_DRIVE_READONLY = "https://www.googleapis.com/auth/drive.readonly"
    const val SCOPE_DOCS_READONLY = "https://www.googleapis.com/auth/documents.readonly"
    const val SCOPE_PHOTOS_PICKER = "https://www.googleapis.com/auth/photospicker.mediaitems.readonly"

    val REQUIRED_SCOPES = listOf(
        SCOPE_DRIVE_READONLY,
        SCOPE_DOCS_READONLY,
        SCOPE_PHOTOS_PICKER
    )
}

// --- Google Docs v1 DTOs ---

data class GoogleDocResponse(
    val title: String? = null,
    val body: GoogleDocBody? = null
)

data class GoogleDocBody(
    val content: List<GoogleDocElement>? = null
)

data class GoogleDocElement(
    val paragraph: GoogleDocParagraph? = null
)

data class GoogleDocParagraph(
    val elements: List<GoogleDocParagraphElement>? = null
)

data class GoogleDocParagraphElement(
    val textRun: GoogleDocTextRun? = null
)

data class GoogleDocTextRun(
    val content: String? = null
)

// --- Google Drive v3 DTOs ---

data class DriveFileListResponse(
    val files: List<DriveFileItem>? = null
)

data class DriveFileItem(
    val id: String = "",
    val name: String = "",
    val mimeType: String = "",
    val modifiedTime: String? = null,
    val webViewLink: String? = null
)

// --- Google Photos Picker v1 DTOs ---

data class CreatePickerSessionRequest(
    val pickingConfig: PickerPickingConfig? = null
)

data class PickerPickingConfig(
    val maxItemCount: String = "20"
)

data class PickerSessionResponse(
    val id: String = "",
    val pickerUri: String = "",
    val mediaItemsSet: Boolean? = null,
    val expireTime: String? = null
)

data class PickerMediaItemsResponse(
    val mediaItems: List<PickerMediaItem>? = null
)

data class PickerMediaItem(
    val id: String = "",
    val createTime: String? = null,
    val type: String? = null,
    val mediaFile: PickerMediaFile? = null
)

data class PickerMediaFile(
    val baseUrl: String = "",
    val mimeType: String = "",
    val filename: String = ""
)

// --- Domain Summaries ---

data class SyncedDocument(
    val title: String,
    val excerptLines: List<String>,
    val totalCharacters: Int
)

data class SyncedPhotoItem(
    val id: String,
    val filename: String,
    val mimeType: String,
    val baseUrl: String
)

// --- Retrofit Interfaces ---

interface GoogleDocsApi {
    @GET("v1/documents/{documentId}")
    suspend fun getDocument(
        @Header("Authorization") authHeader: String,
        @Path("documentId") documentId: String
    ): Response<GoogleDocResponse>
}

interface GoogleDriveApi {
    @GET("drive/v3/files")
    suspend fun listFolderFiles(
        @Header("Authorization") authHeader: String,
        @Query("q") query: String,
        @Query("fields") fields: String = "files(id,name,mimeType,modifiedTime,webViewLink)",
        @Query("pageSize") pageSize: Int = 50,
        @Query("orderBy") orderBy: String = "modifiedTime desc"
    ): Response<DriveFileListResponse>
}

interface GooglePhotosPickerApi {
    @POST("v1/sessions")
    suspend fun createSession(
        @Header("Authorization") authHeader: String,
        @Body request: CreatePickerSessionRequest = CreatePickerSessionRequest()
    ): Response<PickerSessionResponse>

    @GET("v1/sessions/{sessionId}")
    suspend fun getSession(
        @Header("Authorization") authHeader: String,
        @Path("sessionId") sessionId: String
    ): Response<PickerSessionResponse>

    @GET("v1/mediaItems")
    suspend fun listMediaItems(
        @Header("Authorization") authHeader: String,
        @Query("sessionId") sessionId: String,
        @Query("pageSize") pageSize: Int = 50
    ): Response<PickerMediaItemsResponse>

    @DELETE("v1/sessions/{sessionId}")
    suspend fun deleteSession(
        @Header("Authorization") authHeader: String,
        @Path("sessionId") sessionId: String
    ): Response<Unit>
}

class GoogleArchivesRepository {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    // Intentionally omit header/body logging so OAuth bearer tokens are never written to Logcat.
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val docsApi: GoogleDocsApi = Retrofit.Builder()
        .baseUrl("https://docs.googleapis.com/")
        .client(httpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GoogleDocsApi::class.java)

    private val driveApi: GoogleDriveApi = Retrofit.Builder()
        .baseUrl("https://www.googleapis.com/")
        .client(httpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GoogleDriveApi::class.java)

    private val photosPickerApi: GooglePhotosPickerApi = Retrofit.Builder()
        .baseUrl("https://photospicker.googleapis.com/")
        .client(httpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GooglePhotosPickerApi::class.java)

    private fun bearerHeader(token: String) = "Bearer $token"

    suspend fun fetchSpecDocument(accessToken: String): Result<SyncedDocument> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = docsApi.getDocument(
                    authHeader = bearerHeader(accessToken),
                    documentId = AstralArchiveLinks.SPEC_DOC_ID
                )
                if (!response.isSuccessful) {
                    error(formatHttpError("Google Docs", response.code()))
                }
                val doc = response.body() ?: error("Empty document response.")
                val lines = buildList {
                    doc.body?.content.orEmpty().forEach { element ->
                        val text = element.paragraph?.elements
                            .orEmpty()
                            .joinToString("") { it.textRun?.content.orEmpty() }
                            .trim()
                        if (text.isNotEmpty()) add(text)
                    }
                }
                val totalChars = lines.sumOf { it.length }
                SyncedDocument(
                    title = doc.title?.ifBlank { "AstralSync Specification" } ?: "AstralSync Specification",
                    excerptLines = lines.take(18),
                    totalCharacters = totalChars
                )
            }
        }

    suspend fun fetchDriveFolder(accessToken: String): Result<List<DriveFileItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeFolderId = AstralArchiveLinks.DRIVE_FOLDER_ID.replace("'", "")
                val response = driveApi.listFolderFiles(
                    authHeader = bearerHeader(accessToken),
                    query = "'$safeFolderId' in parents and trashed = false"
                )
                if (!response.isSuccessful) {
                    error(formatHttpError("Google Drive", response.code()))
                }
                response.body()?.files.orEmpty()
            }
        }

    suspend fun createPhotosPickerSession(accessToken: String): Result<PickerSessionResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = photosPickerApi.createSession(authHeader = bearerHeader(accessToken))
                if (!response.isSuccessful) {
                    error(formatHttpError("Google Photos Picker", response.code()))
                }
                val session = response.body() ?: error("Empty picker session response.")
                if (session.id.isBlank() || !session.pickerUri.startsWith("https://")) {
                    error("Invalid picker session URI returned.")
                }
                session
            }
        }

    suspend fun fetchSelectedPhotos(
        accessToken: String,
        sessionId: String
    ): Result<List<SyncedPhotoItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val sessionResp = photosPickerApi.getSession(
                authHeader = bearerHeader(accessToken),
                sessionId = sessionId
            )
            if (!sessionResp.isSuccessful) {
                error(formatHttpError("Google Photos Picker", sessionResp.code()))
            }
            if (sessionResp.body()?.mediaItemsSet != true) {
                error("Selection not yet confirmed in Google Photos Picker.")
            }

            val itemsResp = photosPickerApi.listMediaItems(
                authHeader = bearerHeader(accessToken),
                sessionId = sessionId
            )
            if (!itemsResp.isSuccessful) {
                error(formatHttpError("Google Photos Picker", itemsResp.code()))
            }

            val mapped = itemsResp.body()?.mediaItems.orEmpty().mapNotNull { item ->
                val file = item.mediaFile ?: return@mapNotNull null
                if (!file.baseUrl.startsWith("https://")) return@mapNotNull null
                SyncedPhotoItem(
                    id = item.id,
                    filename = file.filename.ifBlank { "Clock Design" },
                    mimeType = file.mimeType,
                    baseUrl = file.baseUrl
                )
            }

            runCatching {
                photosPickerApi.deleteSession(
                    authHeader = bearerHeader(accessToken),
                    sessionId = sessionId
                )
            }

            mapped
        }
    }

    private fun formatHttpError(service: String, code: Int): String = when (code) {
        401 -> "$service authorization expired. Reconnect Google Account to continue."
        403 -> "$service access denied. Ensure the corresponding API is enabled and permissions were granted."
        404 -> "$service resource was not found or is unavailable to this Google account."
        else -> "$service request returned HTTP $code."
    }
}
