package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.Texts;

public record FxiaokeObjectDescribeCredential(
        String corpAccessToken,
        String corpId,
        String currentOpenUserId
) {

    public FxiaokeObjectDescribeCredential {
        corpAccessToken = Texts.requireText(corpAccessToken, "corpAccessToken");
        corpId = Texts.requireText(corpId, "corpId");
        currentOpenUserId = Texts.requireText(currentOpenUserId, "currentOpenUserId");
    }
}
