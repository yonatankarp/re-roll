package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.store.ForgetToken
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.StoreTokens

/** [ForgetToken]: the store's token forgotten by [tokens]. */
class ForgetTokenService(private val tokens: StoreTokens) : ForgetToken {
    override operator fun invoke(repo: StoreRepo) {
        tokens.forget(repo)
    }
}
