
package com.example.chatonline

object ApiConfig {

    const val BASE_URL = "http://10.0.2.2:3000"

    const val REGISTER_URL = "$BASE_URL/api/auth/register"
    const val LOGIN_URL = "$BASE_URL/api/auth/login"

    const val USERS_URL = "$BASE_URL/api/users"

    const val SEND_MESSAGE_URL = "$BASE_URL/api/messages"
    const val GET_MESSAGES_URL = "$BASE_URL/api/messages"

    // API cuoc tro chuyen
    const val CONVERSATIONS_URL = "$BASE_URL/api/conversations"

    // API quan ly thanh vien nhom
    const val GROUP_MEMBERS_URL = "$CONVERSATIONS_URL"
}
