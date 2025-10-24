package com.example.myapplication

import android.content.Context
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DriveRepository(private val context: Context) {
    
    fun getSignInOptions(): GoogleSignInOptions {
        return GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DriveScopes.DRIVE_READONLY))
            .build()
    }
    
    suspend fun loadDriveSongs(account: GoogleSignInAccount): List<Song> = withContext(Dispatchers.IO) {
        val credential = GoogleAccountCredential.usingOAuth2(
            context, listOf(DriveScopes.DRIVE_READONLY)
        )
        credential.selectedAccount = account.account
        
        val drive = Drive.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            credential
        ).setApplicationName("Music Player").build()
        
        val songs = mutableListOf<Song>()
        val result = drive.files().list()
            .setQ("mimeType contains 'audio/' and trashed=false")
            .setFields("files(id, name, size)")
            .execute()
        
        result.files.forEach { file ->
            songs.add(
                Song(
                    id = file.id.hashCode().toLong(),
                    title = file.name.substringBeforeLast("."),
                    artist = "Google Drive",
                    uri = "https://www.googleapis.com/drive/v3/files/${file.id}?alt=media",
                    duration = 0L
                )
            )
        }
        songs
    }
}
