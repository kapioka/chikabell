package com.chikabell.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SavedPlacesMapDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<UiAccessibilityPreviewActivity>()

    @Test fun listKeepsDistanceSortAndDetailsAfterSavingAndTabChanges() {
        compose.onNodeWithText("登録順").performClick()
        compose.onNodeWithText("最近更新順").performClick()
        compose.onNodeWithText("距離順").assertIsDisplayed()

        // The fixture supplies distances; no actual GPS is needed by this test.
        compose.onNodeWithContentDescription("文字拡大で確認する登録地点の詳細を表示").performClick()
        compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("地点メニュー"))[0].performClick()
        compose.onNodeWithText("編集").performClick()
        compose.onNodeWithText("地点を編集").assertIsDisplayed()
        compose.onNodeWithText("保存").performClick()

        compose.onNodeWithText("距離順").assertIsDisplayed()
        compose.onNodeWithContentDescription("文字拡大で確認する登録地点の詳細を非表示").assertIsDisplayed()
        compose.onNodeWithText("設定").performClick()
        compose.onNodeWithText("地点").performClick()
        compose.onNodeWithText("距離順").assertIsDisplayed()
    }

    @Test fun readyMapExposesRecoveryAndSavedPlaceList() {
        compose.onNodeWithText("登録地点を地図で見る").performClick()
        // Native readiness now requires a visible marker and attribution inside the WebView.
        compose.waitUntil(timeoutMillis = 8_000) {
            compose.onAllNodes(androidx.compose.ui.test.hasText("地図が出ないとき"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("地図が出ないとき").performClick()
        compose.onNodeWithText("地図画面を開けませんでした。登録地点は保存済みです。").assertIsDisplayed()
        compose.onNodeWithText("下の一覧から個別の地図を開けます。").assertIsDisplayed()
        compose.onNodeWithText("もう一度読み込む").performClick()
        compose.waitUntil(timeoutMillis = 8_000) {
            compose.onAllNodes(androidx.compose.ui.test.hasText("地図が出ないとき"))
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test fun opensAllPlacesIncludingTheOneWithNotificationsOffAndReturnsToList() {
        compose.onNodeWithText("通知オフ").assertIsDisplayed()
        compose.onNodeWithText("登録地点を地図で見る").assertIsDisplayed().performClick()
        compose.onNodeWithText("登録地点の地図").assertIsDisplayed()
        compose.onNodeWithText("登録地点 2 件 ・ ピンを押すと名前を表示").assertIsDisplayed()
        compose.onNodeWithContentDescription("地点一覧に戻る").performClick()
        compose.onNodeWithText("登録地点を地図で見る").assertIsDisplayed()
    }
}
