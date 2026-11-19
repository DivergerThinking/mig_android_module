package com.diverger.mig_android_sdk.data

import com.diverger.mig_android_sdk.auth.SessionProfile
import com.diverger.mig_android_sdk.network.MigHttp
import com.diverger.mig_android_sdk.support.EnvironmentManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.Query

/** In-memory state of the signed-in member. Identity comes from the web session, never from the host. */
object UserManager {
    private var user: User? = null
    private val _selectedTeam = MutableStateFlow<Team?>(null)
    val selectedTeam: StateFlow<Team?> = _selectedTeam

    var logo: Int? = null
    var qr_logo: Int? = null

    private var cachedApi: Pair<String, ApiService>? = null

    /** Rebuilt only when the environment changes between launches. */
    private val apiService: ApiService
        @Synchronized get() {
            val baseUrl = EnvironmentManager.getBaseUrl()
            cachedApi?.takeIf { it.first == baseUrl }?.let { return it.second }
            return MigHttp.retrofit(baseUrl).create(ApiService::class.java).also { cachedApi = baseUrl to it }
        }

    /** Loads the member from the session profile plus its teams. */
    suspend fun initialize(profile: SessionProfile): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val teams = apiService.getTeamsByUser(profile.id).data
            user = User.from(profile).copy(teams = teams)
            _selectedTeam.value = teams.firstOrNull()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUser(userId: String, dni: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                apiService.updateUserDNI(userId = userId, userRequest = UserDNIRequest(dni = dni))
                user?.dni = dni
                Result.success(Unit)
            } catch (e: HttpException) {
                if (e.code() == 400 || e.code() == 409) Result.failure(DuplicateDocumentException())
                else Result.failure(e)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun getUser(): User? = user

    fun getSelectedTeam(): Team? = _selectedTeam.value

    fun setSelectedTeam(team: Team) {
        _selectedTeam.value = team
    }

    fun clear() {
        user = null
        _selectedTeam.value = null
    }

    interface ApiService {
        @GET("teams")
        suspend fun getTeamsByUser(
            @Query("filter[users][users_id][_eq]") userId: String,
            @Query("fields") fields: String = "id,name,description,picture,apply_membership,status,discord,users.roles.*,users.users_id.id,users.users_id.username,users.users_id.avatar,users.users_id.email,competitions.competitions_id,date_edited",
        ): TeamResponse

        @PATCH("users/{userId}")
        suspend fun updateUserDNI(
            @Path("userId") userId: String,
            @Body userRequest: UserDNIRequest,
        ): SingleUserResponse
    }
}
