package ai.maidmatch.`object`

import ai.maidmatch.models.InterviewItem
import ai.maidmatch.models.InterviewLocation
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.OfficeLocationResponse
import ai.maidmatch.models.StaffItem
import ai.maidmatch.models.WorkerItem
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule

object JsonUtil {
    val instance: Json = Json {
        ignoreUnknownKeys = true
        // NOTE (AN-23): strict parsing (isLenient = false) was tried to surface backend contract
        // drift, but runtime-testing showed the backend returns numeric values for several
        // String-typed fields (e.g. data.worker.type = 1), which lenient mode silently coerces.
        // Strict mode rejects those real responses (login/profile crash). Until the models are
        // audited against the live API and the type mismatches reconciled, lenient stays ON so the
        // app keeps working. The error-reporting half of AN-23 (ApiCallback.getErrorMessage no
        // longer swallows parse failures) is retained.
        isLenient = true
        encodeDefaults = true
        prettyPrint = false
        allowStructuredMapKeys = true
        // Enables @JsonNames alternative keys (kotlinx's default). Needed so a field can accept more
        // than one backend key — e.g. FindJobResponseItem.head_line maps both "head_line" and the
        // newer "j_headline" the find-job / job-details endpoints send.
        useAlternativeNames = true
        explicitNulls = false
        classDiscriminator = "type"
        serializersModule = SerializersModule {
            contextual(LoginResponse::class, LoginResponse.serializer())
            contextual(WorkerItem::class, WorkerItem.serializer())
            contextual(StaffItem::class, StaffItem.serializer())
            contextual(InterviewItem::class, InterviewItem.serializer())
            contextual(InterviewLocation::class, InterviewLocation.serializer())
            contextual(OfficeLocationResponse::class, OfficeLocationResponse.serializer())
            // Add contextual serializers for every type that could be in Any
        }
    }
}
