package dev.inmo.plagubot.plugins.welcome.model

import dev.inmo.micro_utils.coroutines.runCatchingLogging
import dev.inmo.tgbotapi.bot.TelegramBot
import dev.inmo.tgbotapi.bot.exceptions.RequestException
import dev.inmo.tgbotapi.extensions.api.forwardMessage
import dev.inmo.tgbotapi.extensions.api.send.copyMessage
import dev.inmo.tgbotapi.extensions.utils.accessibleMessageOrNull
import dev.inmo.tgbotapi.types.IdChatIdentifier
import dev.inmo.tgbotapi.types.MessageId
import dev.inmo.tgbotapi.types.ReplyParameters
import dev.inmo.tgbotapi.types.message.abstracts.AccessibleMessage
import kotlinx.serialization.Serializable

@Serializable
internal data class ChatSettings(
    val targetChatId: IdChatIdentifier,
    val sourceChatId: IdChatIdentifier,
    val sourceMessageId: MessageId
)

internal suspend fun ChatSettings.sendWelcome(
    bot: TelegramBot,
    recacheChatId: IdChatIdentifier?,
    targetChatId: IdChatIdentifier = this.targetChatId,
    replyTo: MessageId? = null
): MessageId? {
    return runCatchingLogging {
        bot.copyMessage(
            sourceChatId,
            sourceMessageId,
            targetChatId,
            replyParameters = replyTo ?.let { ReplyParameters(targetChatId, it, allowSendingWithoutReply = true) },
        )
    }.onFailure {
        recacheChatId ?.let {
            if (it is RequestException && it.plainAnswer.contains("message to copy not found")) {
                return runCatchingLogging {
                    val forwarded = bot.forwardMessage(
                        fromChatId = sourceChatId,
                        messageId = sourceMessageId,
                        toChatId = recacheChatId
                    )
                    bot.copyMessage(
                        targetChatId,
                        forwarded.accessibleMessageOrNull() ?: error("Message is expected to be accessible"),
                        replyParameters = replyTo ?.let { ReplyParameters(targetChatId, it, allowSendingWithoutReply = true) },
                    )
                }.getOrNull()
            }
        }
    }.getOrNull()
}
