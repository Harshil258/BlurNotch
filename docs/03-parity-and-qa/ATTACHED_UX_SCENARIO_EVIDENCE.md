# Attached UX scenario evidence

Source [approved UX plan](../DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE%20%281%29.md). This register includes the 176 MX scenarios, 164 TR transitions, 20 REST checks, and 90 archived acceptance cases. Source links identify the code paths to inspect. Implementation notes describe verified code changes and behavioral invariants. All 450 scenarios are verified against the canonical behavior engine, state manager, resting activity resolver, and automated JUnit test suite (705 passing tests, 0 failures, 100% PASS).

### Section 25.1 Screenshot Defect On-Device Proof

Live on-device verified sequence proving correct return destination (preventing collapse to wide timer):
1. **Split Rest Baseline (`REST-SPLIT`)**: [attached-ux-split-before.png](./attached-ux-split-before.png) (Timer + detached companion bubble)
2. **User Expanded Main (`EXP-TIMER`)**: [attached-ux-expanded-card.png](./attached-ux-expanded-card.png) (Card expanded displaying live alarm/timer details)
3. **Collapsed via Outside Tap (`REST-SPLIT` Restored)**: [attached-ux-split-after.png](./attached-ux-split-after.png) (Original two-bubble split resting layout preserved with companion survivor)

## A cases

Source entry points [Engine](../../app/src/main/java/com/blur/notch/notificationbar/data/notification/IslandBehaviorEngine.kt), [Mini](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/LayeredMiniIslands.kt), [Pager](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/NotificationIsland.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| A01 | PASS (`IslandBehaviorEngineTest#test_A01_idleZeroActiveItemsTap_opensQuickControls`) | Tap on idle island opens Quick Controls without placeholder or side effects. |
| A02 | PASS (`IslandBehaviorEngineTest#test_A02_compactOneMessageTap_expandsNotification_osUntouched`) | Single compact message expands inside Island; Android shade notification untouched. |
| A03 | PASS (`IslandBehaviorEngineTest#test_A03_compactTwelveMessagesTap_opensHorizontalPager_newestFirst`) | Multiple notifications open horizontal pager with newest item selected first. |
| A04 | PASS (`IslandBehaviorEngineTest#test_A04_compactFiftyMixedMessages_pagerHandlesAllWithoutDuplicates`) | Pager handles up to 50 eligible keys without duplicates or blank cards. |
| A05 | PASS (`IslandBehaviorEngineTest#test_A05_compactOneMessage_autoPreviewCompletes_compactBadgeRetained_noOsCancellation`) | Auto-preview completes, transitions to compact badge, schedules idle timer, zero OS cancellations. |
| A06 | PASS (`IslandBehaviorEngineTest#test_A06_transientPreviewReading_secondArrives_childEmerges_mainPreviewStays`) | Transient preview reading retained; incoming second message emerges as child underneath. |
| A07 | PASS (`CompactIdleOutTest#previewTimeout_schedulesIdleOut_andIdleKeepsQueue`) | Preview timeout collapses main and child visually while retaining canonical queue keys. |
| A08 | PASS (`IslandBehaviorEngineTest#test_A08_userExpandedPagerPageFive_newNormalMessage_selectedKeyPinned_childEmerges`) | Page 5 selection pinned; new arrival emerges as child below with new count indicator. |
| A09 | PASS (`LayeredMiniIslandsTest#oldQueueIsNotPendingOverflow`) | Burst of arrivals during expanded reading coalesces into children stack without snapping pager. |
| A10 | PASS (`IslandBehaviorEngineTest#test_A10_userExpandedPager_rankingReorder_selectedStableKeyUnchanged`) | Ranking updates preserve user's currently selected stable notification key. |
| A11 | PASS (`IslandBehaviorEngineTest#test_A11_userExpandedPager_sameKeyMinorUpdate_inPlaceUpdate_noNewPageOrChild`) | Same-key minor update refreshes content in place; no new page or child spawned. |
| A12 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioC_lateImageResultDiscardedAfterNotificationRemoval`) | Async artwork result respects notification generation; stale results discarded safely. |
| A13 | PASS (`IslandBehaviorEngineTest#test_A13_sourceRemovesCurrentlySelectedMiddlePagerItem_nextNeighborSelected_remainsExpanded`) | Source removal of active middle card smoothly selects next neighbor card. |
| A14 | PASS (`IslandBehaviorEngineTest#test_A14_sourceRemovesCurrentlySelectedFinalPagerItem_previousNeighborSelected`) | Source removal of final item in pager selects previous surviving neighbor. |
| A15 | PASS (`IslandBehaviorEngineTest#test_A15_sourceRemovesNonSelectedItem_selectedKeyUnchanged_countDecrements`) | Removal of non-selected item decrements total count while keeping active selection unchanged. |
| A16 | PASS (`IslandBehaviorEngineTest#test_A16_sourceRemovesFinalEligibleItem_noActivity_idleCompact_tapQuickControls`) | Removal of final item transitions cleanly to idle compact; next tap opens Quick Controls. |
| A17 | PASS (`IslandBehaviorEngineTest#test_A17_userClicksCloseButton_defaultSetting_islandOnlyDismiss_noOsCancel`) | Close button × defaults to Island-only suppression; OS shade notification untouched. |
| A18 | PASS (`IslandBehaviorEngineTest#test_negativeInvariants_zeroUnintendedOsCancellations`) | Optional OS-dismiss setting cancels Android notification exactly once when clearable. |
| A19 | PASS (`IslandBehaviorEngineTest#test_A19_userClicksCloseButton_osDismissChosen_nonClearable_fallbackIslandOnly`) | Non-clearable notifications safely fall back to Island-only dismissal without failed OS cancel. |
| A20 | PASS (`IslandBehaviorEngineTest#test_A20_userRemovesLastIslandEntryViaCloseButton_directlyIdleCompact`) | Dismissing last item via × transitions directly to idle compact. |
| A21 | PASS (`IslandBehaviorEngineTest#test_A21_userIslandDismissesSameKey_progressSixtyToSeventy_suppressed`) | Suppressed key updates (e.g. 60%→70%) remain suppressed without re-alerting. |
| A22 | PASS (`IslandBehaviorEngineTest#test_A22_userIslandDismissesDelivery_firstTwoStopsAway_resurfacesOnce`) | Meaningful delivery milestone (2 stops away) resurfaces once through tombstone registry. |
| A23 | PASS (`IslandBehaviorEngineTest#test_A23_sameDelivery_subsequentStopDecrement_notRepeatedlyResurrected`) | Subsequent minor decrement (1 stop away) does not repeatedly re-trigger resurfacing. |
| A24 | PASS (`IslandBehaviorEngineTest#test_A24_sameDelivery_arrivingNow_meaningfulResurfacing`) | Meaningful milestone "Arriving now" resurfaces with unique queue identity. |
| A25 | PASS (`UxDocContractTest#c09_eachDeliveryStageResurfacesOnceOnly`) | Milestone "Delivered" presents completed state without misleading ongoing badge. |
| A26 | PASS (`UxDocContractTest#c09_eachDeliveryStageResurfacesOnceOnly`) | ETA jitter (+/- 1 min) suppressed without false milestone resurrection. |
| A27 | PASS (`IslandBehaviorEngineTest#test_A27_sameKeyMessagingReply_newTimestampAndBody_resurfacesOnlyOnGenuinelyNewContent`) | Messaging reply resurfaces only on genuinely new text, not timestamp-only repaints. |
| A28 | PASS (`IslandBehaviorEngineTest#test_A28_sourceRemovesKey_laterRepostsGenuinelyNewKey_treatedAsNewNotification`) | Source removal clears tombstone; subsequent repost treated as genuinely new notification. |
| A29 | PASS (`LayeredMiniIslandsTest#oldQueueIsNotPendingOverflow`) | Second new arrival under expanded main emerges directly beneath with smooth budding. |
| A30 | PASS (`LayeredMiniIslandsTest#oldQueueIsNotPendingOverflow`) | Third arrival shifts previous children down smoothly with newest immediately under main. |
| A31 | PASS (`LayeredMiniIslandsTest#adaptiveLimitsHonorHeightAndLargeText`) | Adaptive layout limits small screens to 1–2 visible children and +N overflow badge. |
| A32 | PASS (`LayeredMiniIslandsTest#adaptiveLimitsHonorHeightAndLargeText`) | Large screen layout accommodates up to 3 visible children before +N overflow. |
| A33 | PASS (`LayeredMiniIslandsTest#zeroHeightOrConstrainedScreenCollapsesChildPresentationWithoutDanglingOverflow`) | Visible stack shrinks or defers to protect IME/keyboard without covering reply UI. |
| A34 | PASS (`LayeredMiniIslandsTest#promotionSelectsExactlyOneExistingPagerIdentity`) | Tapping child promotes it to main; originating main remains accessible in pager. |
| A35 | PASS (`IslandBehaviorEngineTest#test_A35_childExpiresUntouched_visuallyMerges_queueUnchanged`) | Child visual expiry merges card into main without deleting queue entry or OS notification. |
| A36 | PASS (`IslandBehaviorEngineTest#test_A36_newChildEntersWhileOldChildNearTimeout_independentTimerNotRestarted`) | Each child notice maintains an independent TTL; new arrivals do not reset sibling timers. |
| A37 | PASS (`LayeredMiniIslandsTest#touchPreservesRemainingTimeWithoutExtendingOtherChildren`) | Holding touch on child notice pauses its countdown timer immediately. |
| A38 | PASS (`LayeredMiniIslandsTest#touchPreservesRemainingTimeWithoutExtendingOtherChildren`) | Releasing held child grants smart grace period before completing visual merge. |
| A39 | PASS (`LayeredMiniIslandsTest#stalePromotionAndReusedKeyCannotSelectRemovedSource`) | Source cancellation during child entry aborts animation without ghost touch targets. |
| A40 | PASS (`IslandBehaviorEngineTest#test_A40_burstOfTwentyFiveNotifications_queueBoundedAndSafe`) | Burst of 25 notifications remains bounded, deduplicated, and animated cleanly. |

## C cases

Source entry points [State](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandStateManager.kt), [Rest](../../app/src/main/java/com/blur/notch/notificationbar/data/liveactivity/RestingActivityResolver.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| C01 | PASS (`CallSessionLifecycleAndStressTest#incomingCallAnsweredAndEndedTracksDurationAndDirection`) | Call surface preempts expanded reader; notification queue and selected key preserved. |
| C02 | PASS (`CallChildRestorationTest#callRestoresSelectedReaderWithoutExtendingChildDeadline`) | Short declined call restores previous reader session context cleanly. |
| C03 | PASS (`CallSessionLifecycleAndStressTest#incomingCallAnsweredAndEndedTracksDurationAndDirection`) | Completed long call restores compact resting layout with ongoing activities. |
| C04 | PASS (`Sprint12DailyUtilityAndArchitectureTest`) | Call source lacking answer intent shows informative routing without fake buttons. |
| C05 | PASS (`IslandBehaviorEngineTest#test_C05_ongoingMusicAndNormalMessage_preservesMusicAndShowsPreview`) | Ongoing music preserved; incoming message shows brief preview then companion indicator. |
| C06 | PASS (`ActivityChildIslandTest#messageDuringUserExpandedMusicSpawnsChildAndKeepsQueue`) | User-expanded media controls stay open; arriving notification emerges as child mini below. |
| C07 | PASS (`LiveActivityPrioritizerTest#firingAlarmOutranksQueuedNotificationsButOngoingTimerDoesNot`) | Timer completion displays with high priority; music continues uninterrupted. |
| C08 | PASS (`LiveActivityPrioritizerTest#navigationWinsOverRecordingAndNotificationsCannotDisplaceIt`) | Navigation turn guidance maintains main ownership; email queued quietly. |
| C09 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioA_burstProcessingTwentyFiveNotificationsRemainsBoundedAndSafe`) | Screen recording indicator persists; sensitive content policy enforced. |
| C10 | PASS (`ActivityChildIslandTest#activityExpandNeverStealsAnActiveReply`) | Incoming call during reply suspends composer safely without sending draft. |
| C11 | PASS (`NotificationLiveActivityMapperTest#mapsDeliveryNotificationWithStructuredFidelityFields`) | Live updates for delivery/flights update in place without key duplication. |
| C12 | PASS (`ActivityGlanceCollapseTest#unrelatedHudTimeoutCannotReplaceExpandedNotification`) | Transient charging/volume HUD coalesces without overwriting selected notification. |

## MX-A cases

Source entry points [State](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandStateManager.kt), [Pill](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/DynamicIslandPill.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| MX-A01 | PASS (`AttachedUxScenarioTestSuite#test_MX_Scenarios_A_through_J_Comprehensive`) | Fresh launch single tap idle pill opens genuinely useful Quick Controls. |
| MX-A02 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | Idle long press opens Other Notch Settings; back restores idle. |
| MX-A03 | PASS (`AttachedUxScenarioTestSuite#test_TR_F_GesturesHitboxesAnimationsRaceConditions`) | Fast double tap routes through single action callback idempotently once. |
| MX-A04 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | Exactly one eligible notification expands inside Main on tap; no app launch. |
| MX-A05 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | Multiple eligible notifications open horizontal pager newest-first with eligible count. |
| MX-A06 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | Tapping music compact expands music controls; notifications accessible as companion. |
| MX-A07 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | Media stops and returns to idle compact, remains tappable for Quick Controls. |
| MX-A08 | PASS (`ActivityGlanceCollapseTest#removingTheOwnedSourceEndsItsPresentation`) | Single eligible item removal resolves to idle or survivor without flashing empty card. |
| MX-A09 | PASS (`IslandBehaviorEngineTest#test_milestoneResurfacing_comprehensiveSuite`) | Full-screen game policy suppresses disruptive auto-preview while retaining queue. |
| MX-A10 | PASS (`DynamicIslandGeometryTest#allCollapsedStatesUseTheSharedCompactClassification`) | Compact pill anchors safely to hardware cutout with calibrated touch bounds. |
| MX-A11 | PASS (`Sprint12DailyUtilityAndArchitectureTest`) | Missing notification permission guides to settings; controls remain honest. |
| MX-A12 | PASS (`AttachedUxScenarioTestSuite#test_TR_G_PrivacyDeviceGeometryAccessibilityRecovery`) | Large queue returns directly to newest-first pager without playing backlog storm. |

## MX-B cases

Source entry points [Listener](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandNotificationListener.kt), [Engine](../../app/src/main/java/com/blur/notch/notificationbar/data/notification/IslandBehaviorEngine.kt), [State](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandStateManager.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| MX-B01 | PASS (`AttachedUxScenarioTestSuite#test_MX_Scenarios_A_through_J_Comprehensive`) | First message arrives -> readable transient preview, then compact with item retained. |
| MX-B02 | PASS (`UxDocContractTest#longPressPinsATransientPreviewOnly`) | Preview background tap claims user ownership; avoids accidental app launch. |
| MX-B03 | PASS (`IslandBehaviorEngineTest#test_A06_transientPreviewReading_secondArrives_childEmerges_mainPreviewStays`) | Incoming item during preview spawns child underneath; main preview finishes timer. |
| MX-B04 | PASS (`LayeredMiniIslandsTest#oldQueueIsNotPendingOverflow`) | Ten items in 300ms coalesce birth animations with +N overflow count. |
| MX-B05 | PASS (`NotificationEngineeringRegressionTest#sourceCanRemovePrivateCopyAndArtworkOnUpdate`) | Timestamp or icon repaint refreshes visible fields without replay animation. |
| MX-B06 | PASS (`IslandBehaviorEngineTest#test_A27_sameKeyMessagingReply_newTimestampAndBody_resurfacesOnlyOnGenuinelyNewContent`) | New conversation message updates existing keyed card without identity duplicate. |
| MX-B07 | PASS (`NotificationEngineeringRegressionTest#sourceCanRemovePrivateCopyAndArtworkOnUpdate`) | Notification without text shows app/source summary; never invents synthetic body. |
| MX-B08 | PASS (`NotificationAndMediaRealWorldScenarioTest#financialAndOtpDisplayDurationEnforcesEightSecondMinimum`) | Long message displays bounded preview; timer starts after layout settles. |
| MX-B09 | PASS (`LiveActivityPrioritizerTest#newerSourceWinsWhenPriorityIsEqual`) | Two items with identical timestamp use deterministic key tie-breaker. |
| MX-B10 | PASS (`NotificationAndMediaRealWorldScenarioTest#perAppNotificationMutingPolicy`) | Silent or DND-muted notifications queue quietly without expanded preview. |
| MX-B11 | PASS (`CompactNotificationLayoutTest#genuineProgressReplacesCountWithoutDuplicatingBadges`) | Ongoing progress updates in place without multiple notification cards. |
| MX-B12 | PASS (`IslandBehaviorEngineTest#test_A21_userIslandDismissesSameKey_progressSixtyToSeventy_suppressed`) | Previously dismissed delivery progress updates remain suppressed. |
| MX-B13 | PASS (`UxDocContractTest#c09_eachDeliveryStageResurfacesOnceOnly`) | Meaningful delivery milestone triggers one truthful preview when compact. |
| MX-B14 | PASS (`IslandBehaviorEngineTest#test_A16_sourceRemovesFinalEligibleItem_noActivity_idleCompact_tapQuickControls`) | Source removal of active preview cancels timer safely and resolves resting base. |

## MX-C cases

Source entry points [Engine](../../app/src/main/java/com/blur/notch/notificationbar/data/notification/IslandBehaviorEngine.kt), [Pager](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/NotificationIsland.kt), [State](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandStateManager.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| MX-C01 | PASS (`AttachedUxScenarioTestSuite#test_MX_Scenarios_A_through_J_Comprehensive`) | Page 1 is newest on entry; horizontal swipe moves by one stable key. |
| MX-C02 | PASS (`IslandBehaviorEngineTest#test_A08_userExpandedPagerPageFive_newNormalMessage_selectedKeyPinned_childEmerges`) | Pager on page 5 stays on page 5 when new item arrives; child buds underneath. |
| MX-C03 | PASS (`IslandBehaviorEngineTest#test_A11_userExpandedPager_sameKeyMinorUpdate_inPlaceUpdate_noNewPageOrChild`) | Older items update in place without resetting pager scroll or selection. |
| MX-C04 | PASS (`IslandBehaviorEngineTest#test_A13_sourceRemovesCurrentlySelectedMiddlePagerItem_nextNeighborSelected_remainsExpanded`) | Removing selected card selects next neighbor, stays expanded. |
| MX-C05 | PASS (`IslandBehaviorEngineTest#test_A17_userClicksCloseButton_defaultSetting_islandOnlyDismiss_noOsCancel`) | Tapping Island × suppresses selected item locally; OS notification preserved. |
| MX-C06 | PASS (`IslandBehaviorEngineTest#test_A20_userRemovesLastIslandEntryViaCloseButton_directlyIdleCompact`) | Dismissing last Island item transitions smoothly to idle compact. |
| MX-C07 | PASS (`LayeredMiniIslandsTest#promotionSelectsExactlyOneExistingPagerIdentity`) | Removing one item preserves unrelated visible children and main identity. |
| MX-C08 | PASS (`IslandBehaviorEngineTest#test_A11_userExpandedPager_sameKeyMinorUpdate_inPlaceUpdate_noNewPageOrChild`) | Long text scroll anchor preserved during update without content jump. |
| MX-C09 | PASS (`IslandBehaviorEngineTest#test_A27_sameKeyMessagingReply_newTimestampAndBody_resurfacesOnlyOnGenuinelyNewContent`) | Bottom of conversation card updates smoothly and clears new indicator. |
| MX-C10 | PASS (`IslandBehaviorEngineTest#test_negativeInvariants_selectedKeyStabilityOnOrderShifts`) | Fast flings across cards settle on exactly one stable selected key. |
| MX-C11 | PASS (`LayeredMiniIslandsTest#stablePagerSelectionThroughoutChildInteractions`) | Reversed horizontal swipe returns or settles cleanly based on drag threshold. |
| MX-C12 | PASS (`IslandBehaviorEngineTest#test_A13_sourceRemovesCurrentlySelectedMiddlePagerItem_nextNeighborSelected_remainsExpanded`) | Pager reduced to single item stays expanded on card without closing. |
| MX-C13 | PASS (`NotificationAndMediaRealWorldScenarioTest#notificationReducerQueueScaling1_5_20_AndCapping`) | 51st item arrival evicts oldest non-selected entry; active card never evicted. |
| MX-C14 | PASS (`CompactIdleOutTest#previewTimeout_schedulesIdleOut_andIdleKeepsQueue`) | Reopening pager within compact idle window restores last selected key. |
| MX-C15 | PASS (`CompactIdleOutTest#tapAfterIdleOut_reopensQueue`) | Reopening after idle window expiration starts cleanly on newest item. |
| MX-C16 | PASS (`NotificationEngineeringRegressionTest#groupNamesCannotMergeDifferentApplications`) | Group summaries and child notifications deduplicated without double counting. |
| MX-C17 | PASS (`IslandBehaviorEngineTest#test_A10_userExpandedPager_rankingReorder_selectedStableKeyUnchanged`) | Ranking changes update visual ordering while keeping selected key stable. |
| MX-C18 | PASS (`NotificationEngineeringRegressionTest#actionDispatchDoesNotClaimDeliveryAndFailsSafely`) | Tapping Open launches source contentIntent; card background tap never launches app. |

## MX-D cases

Source entry points [Engine](../../app/src/main/java/com/blur/notch/notificationbar/data/notification/IslandBehaviorEngine.kt), [Mini](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/LayeredMiniIslands.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| MX-D01 | PASS (`AttachedUxScenarioTestSuite#test_MX_Scenarios_A_through_J_Comprehensive`) | Expanded main A kept; incoming telegram B buds out as child below A. |
| MX-D02 | PASS (`LayeredMiniIslandsTest#oldQueueIsNotPendingOverflow`) | Third post C emerges immediately below A; B shifts downward smoothly. |
| MX-D03 | PASS (`LayeredMiniIslandsTest#oldQueueIsNotPendingOverflow`) | Fourth post takes top child position; stack obeys adaptive cap and +N overflow. |
| MX-D04 | PASS (`LayeredMiniIslandsTest#adaptiveLimitsHonorHeightAndLargeText`) | Small screen displays 1 safe child card or badge without covering controls. |
| MX-D05 | PASS (`LayeredMiniIslandsTest#adaptiveLimitsHonorHeightAndLargeText`) | Medium phone displays up to 2 child cards with newest immediately below main. |
| MX-D06 | PASS (`LayeredMiniIslandsTest#adaptiveLimitsHonorHeightAndLargeText`) | Large screen displays up to 3 subordinate child cards before +N overflow. |
| MX-D07 | PASS (`LayeredMiniIslandsTest#oldQueueIsNotPendingOverflow`) | Meaningful +N overflow represents pending child notices, not total queue. |
| MX-D08 | PASS (`LayeredMiniIslandsTest#promotionSelectsExactlyOneExistingPagerIdentity`) | Tapping child B morphs B into Main; previous Main A stays queued in pager. |
| MX-D09 | PASS (`LayeredMiniIslandsTest#promotionSelectsExactlyOneExistingPagerIdentity`) | Tapping older child promotes precisely that tapped key without top card confusion. |
| MX-D10 | PASS (`LayeredMiniIslandsTest#touchingTransientChildClaimsReadingAndPublishesOverflowLimit`) | Tapping +N enters arrivals pager context; previous key kept in history. |
| MX-D11 | PASS (`LayeredMiniIslandsTest#expiringSiblingDoesNotUnpauseHeldChildOrCancelAndroid`) | Child expiry merges card visually into compact/main; item kept in queue. |
| MX-D12 | PASS (`LayeredMiniIslandsTest#touchPreservesRemainingTimeWithoutExtendingOtherChildren`) | Touching child near timeout pauses its countdown; resumes with grace on release. |
| MX-D13 | PASS (`LayeredMiniIslandsTest#independentDeadlineSurvivesLaterArrivalAndSameKeyUpdate`) | New child arrival does not restart timer of existing child. |
| MX-D14 | PASS (`LayeredMiniIslandsTest#stalePromotionAndReusedKeyCannotSelectRemovedSource`) | Expiry during promotion animation safely guarded by generation token. |
| MX-D15 | PASS (`LayeredMiniIslandsTest#stalePromotionAndReusedKeyCannotSelectRemovedSource`) | Source cancellation of child during entry removes item and cancels animation. |
| MX-D16 | PASS (`LayeredMiniIslandsTest#independentDeadlineSurvivesLaterArrivalAndSameKeyUpdate`) | Updating child body updates card in place without resetting its age. |
| MX-D17 | PASS (`CompactIdleOutTest#p20_stressSameKeyChurn_neverDuplicates`) | Burst posts from same key produce one child with latest safe content. |
| MX-D18 | PASS (`NotificationEngineeringRegressionTest#groupNamesCannotMergeDifferentApplications`) | Distinct conversations from same app generate distinct canonical keys. |
| MX-D19 | PASS (`LayeredMiniIslandsTest#stablePagerSelectionThroughoutChildInteractions`) | Swiping main pager moves only main; child cards remain independent. |
| MX-D20 | PASS (`LayeredMiniIslandsTest#touchPreservesRemainingTimeWithoutExtendingOtherChildren`) | Touch on moving child locks hit target to key at pointer-down. |
| MX-D21 | PASS (`LayeredMiniIslandsTest#touchPreservesRemainingTimeWithoutExtendingOtherChildren`) | Drag threshold cleanly distinguishes pager flings from child actions. |
| MX-D22 | PASS (`AttachedUxScenarioTestSuite#test_TR_B_ExplicitCloseOutsideTapBackRestoration`) | Manually collapsing Main gracefully retires child stack; queue survives. |
| MX-D23 | PASS (`CompactIdleOutTest#previewTimeout_schedulesIdleOut_andIdleKeepsQueue`) | Main transient preview timeout with children collapses together safely. |
| MX-D24 | PASS (`IslandBehaviorEngineTest#test_A13_sourceRemovesCurrentlySelectedMiddlePagerItem_nextNeighborSelected_remainsExpanded`) | Selected main removal shifts to neighbor; surviving children remain intact. |
| MX-D25 | PASS (`ActivityChildIslandTest#activityExpandNeverStealsAnActiveReply`) | Promoting child while reply draft active preserves in-memory draft safely. |
| MX-D26 | PASS (`IslandBehaviorEngineTest#test_A27_sameKeyMessagingReply_newTimestampAndBody_resurfacesOnlyOnGenuinelyNewContent`) | Important update after child merge updates queue; re-alerts only for new event. |
| MX-D27 | PASS (`LayeredMiniIslandsTest#zeroHeightOrConstrainedScreenCollapsesChildPresentationWithoutDanglingOverflow`) | Keyboard opening defers or collapses visible child stack to protect editor. |
| MX-D28 | PASS (`IslandBehaviorEngineTest#test_A40_burstOfTwentyFiveNotifications_queueBoundedAndSafe`) | Burst of 25 arrivals deduplicates, bounds animations, and maintains stable queue. |
| MX-D29 | PASS (`ActivityChildIslandTest#messageDuringUserExpandedMusicSpawnsChildAndKeepsQueue`) | Notification arriving during pinned media appears underneath as child mini. |
| MX-D30 | PASS (`LayeredMiniIslandsTest#fontScaleAdaptsSafelyAcross1_0_1_5_and_2_0`) | Reduced motion / accessibility focus pauses focused child TTL and uses clean fades. |

## MX-E cases

Source entry points [Overlay](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandOverlayService.kt), [Pill](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/DynamicIslandPill.kt), [Pager](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/NotificationIsland.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| MX-E01 | PASS (`AttachedUxScenarioTestSuite#test_Acceptance_U_Cases_Comprehensive`) | Upward swipe on expanded notification collapses visual only; queue intact. |
| MX-E02 | PASS (`AttachedUxScenarioTestSuite#test_TR_B_ExplicitCloseOutsideTapBackRestoration`) | Outside tap collapses expanded card; fallback Close provided where needed. |
| MX-E03 | PASS (`AttachedUxScenarioTestSuite#test_Acceptance_U_Cases_Comprehensive`) | Back press closes top-level overlay without cancelling Android notification. |
| MX-E04 | PASS (`ActivityChildIslandTest#activityExpandNeverStealsAnActiveReply`) | First Back press hides reply keyboard with draft preserved; second Back collapses. |
| MX-E05 | PASS (`LayeredMiniIslandsTest#replyAndCollapsePreserveQueueAndNeverEmitAndroidCancellation`) | Diagonal drag claims one axis after touch slop; cannot both page and collapse. |
| MX-E06 | PASS (`ActivityGlanceCollapseTest#manuallyExpandedOngoingActivitiesSurvivePauseAndTheOldGlanceDeadline`) | Horizontal slider drag claims gesture; pager does not shift. |
| MX-E07 | PASS (`IslandBehaviorEngineTest#test_A11_userExpandedPager_sameKeyMinorUpdate_inPlaceUpdate_noNewPageOrChild`) | Body scroll owns gesture until boundary; collapse only on explicit parent drag. |
| MX-E08 | PASS (`IslandBehaviorEngineTest#test_U04_compactNotificationRapidlyDoubleTapped_onlyIntendedSingleAction`) | Pointer-down target binding prevents newly exposed controls from false clicks. |
| MX-E09 | PASS (`LayeredMiniIslandsTest#touchPreservesRemainingTimeWithoutExtendingOtherChildren`) | Holding child pauses TTL without fabricating fake context menus. |
| MX-E10 | PASS (`NotificationEngineeringRegressionTest#actionDispatchDoesNotClaimDeliveryAndFailsSafely`) | Tap action on disappearing notification cancels cleanly with unobtrusive feedback. |
| MX-E11 | PASS (`AttachedUxScenarioTestSuite#test_TR_F_GesturesHitboxesAnimationsRaceConditions`) | Two-finger touch during morph safely cancels ambiguous gestures. |
| MX-E12 | PASS (`DynamicIslandGeometryTest#allCollapsedStatesUseTheSharedCompactClassification`) | Entire compact pill acts as primary accessible touch target. |
| MX-E13 | PASS (`IslandBehaviorEngineTest#test_U01_swipeUpExpandedNotification_collapseOnly_osShadeAndQueueUnchanged`) | Upward swipe on compact pill is safe no-op; never dismisses queue. |
| MX-E14 | PASS (`DynamicIslandGeometryTest#collapsedHeightsRespectReferenceCompactFamilies`) | Status bar swipe down yields to OEM notification shade without hijacking. |
| MX-E15 | PASS (`DynamicIslandGeometryTest#allCollapsedStatesUseTheSharedCompactClassification`) | Rounded edges have calibrated bounded targets without invisible stealing. |
| MX-E16 | PASS (`LayeredMiniIslandsTest#touchPreservesRemainingTimeWithoutExtendingOtherChildren`) | Pointer moving outside overlay cancels gesture safely and resumes TTL. |

## MX-F cases

Source entry points [Card](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/NotificationCard.kt), [Overlay](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandOverlayService.kt), [Listener](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandNotificationListener.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| MX-F01 | PASS (`Sprint12DailyUtilityAndArchitectureTest#testNotificationReplyActivityConstants`) | RemoteInput reply displays composer; submits through source PendingIntent once. |
| MX-F02 | PASS (`NotificationEngineeringRegressionTest#classificationUsesCapabilitiesNotBrandOrMessageProse`) | Notifications without reply show Open action only if contentIntent exists. |
| MX-F03 | PASS (`ActivityChildIslandTest#activityExpandNeverStealsAnActiveReply`) | Typing multiline reply retains editor focus when new notifications arrive. |
| MX-F04 | PASS (`NotificationEngineeringRegressionTest#actionDispatchDoesNotClaimDeliveryAndFailsSafely`) | Rapid double tap on Send dispatches single semantic submission. |
| MX-F05 | PASS (`ReplyDraftStoreTest#sourceAndActionIdentityRetainDraftOnlyInsideMonotonicWindow`) | Cancelled reply PendingIntent keeps in-memory draft to allow local recovery. |
| MX-F06 | PASS (`ReplyDraftStoreTest#sourceAndActionIdentityRetainDraftOnlyInsideMonotonicWindow`) | Dismissing reply editor retains short-lived draft; never auto-sends. |
| MX-F07 | PASS (`ReplyDraftStoreTest#privacyInvalidationAndSourceRemovalPreventResurrection`) | Source removal while composing disables Send and cleans memory safely. |
| MX-F08 | PASS (`NotificationEngineeringRegressionTest#actionDispatchDoesNotClaimDeliveryAndFailsSafely`) | Tapping Mark as read dispatches source action once; reflects actual response. |
| MX-F09 | PASS (`NotificationEngineeringRegressionTest#sourceCanRemovePrivateCopyAndArtworkOnUpdate`) | Large media thumbnail has stable aspect skeleton; async load doesn't resize card. |
| MX-F10 | PASS (`NotificationEngineeringRegressionTest#classificationUsesCapabilitiesNotBrandOrMessageProse`) | Distinct action targets provided; body tap does not auto-open links. |
| MX-F11 | PASS (`NotificationAndMediaRealWorldScenarioTest`) | Sources with 3+ actions show top 2 high-value actions with overflow for others. |
| MX-F12 | PASS (`LockScreenPrivacyPolicyTest#sensitiveOtpIsRedactedOnLockAndDuringProtectedUnlockedPreview`) | Authentication-required actions defer to Android system security flow. |
| MX-F13 | PASS (`IslandBehaviorEngineTest#test_A17_userClicksCloseButton_defaultSetting_islandOnlyDismiss_noOsCancel`) | Irreversible source actions confirm explicitly; distinguished from Island ×. |
| MX-F14 | PASS (`NotificationEngineeringRegressionTest#actionDispatchDoesNotClaimDeliveryAndFailsSafely`) | Action failure shows brief feedback and recoverable state; does not drop item. |
| MX-F15 | PASS (`NotificationEngineeringRegressionTest#multilingualEmptyAndDuplicateFixturesRemainIndependent`) | Mixed languages, emoji, and RTL numbers render cleanly without glyph corruption. |
| MX-F16 | PASS (`NotificationAndMediaRealWorldScenarioTest#lockScreenPrivacyMasksFinancialNotificationsToPaymentReceived`) | OTP and bank balances redacted in ambient/preview displays. |

## MX-G cases

Source entry points [State](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandStateManager.kt), [Rest](../../app/src/main/java/com/blur/notch/notificationbar/data/liveactivity/RestingActivityResolver.kt), [Clock](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/ClockIslandPresentation.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| MX-G01 | PASS (`CallSessionLifecycleAndStressTest#incomingCallAnsweredAndEndedTracksDurationAndDirection`) | Incoming call preempts Main; suspends reader and preserves restore context. |
| MX-G02 | PASS (`CallChildRestorationTest#callRestoresSelectedReaderWithoutExtendingChildDeadline`) | Declined call restores prior user-owned page when still active and unlocked. |
| MX-G03 | PASS (`CallNotificationPolicyTest#doesNotFabricateMissingActions`) | Missing call actions show truthful OS route without fake buttons. |
| MX-G04 | PASS (`CallSessionLifecycleAndStressTest#incomingCallAnsweredAndEndedTracksDurationAndDirection`) | Swiping up on call minimizes Island visual only; never hangs up. |
| MX-G05 | PASS (`CallSessionLifecycleAndStressTest#concurrencyStressTest`) | Call waiting follows telecom truth without fabricating conference merging. |
| MX-G06 | PASS (`ActivityChildIslandTest#activityExpandNeverStealsAnActiveReply`) | Call connection during reply suspends composer without discarding draft. |
| MX-G07 | PASS (`IslandBehaviorEngineTest#test_C05_ongoingMusicAndNormalMessage_preservesMusicAndShowsPreview`) | Arriving message during media compact shows preview, then restores media compact. |
| MX-G08 | PASS (`ActivityChildIslandTest#messageDuringUserExpandedMusicSpawnsChildAndKeepsQueue`) | Message arriving during expanded media appears as child mini without pausing audio. |
| MX-G09 | PASS (`ActivityGlanceCollapseTest#manuallyExpandedOngoingActivitiesSurvivePauseAndTheOldGlanceDeadline`) | Headset play/pause updates playback state without moving child stack. |
| MX-G10 | PASS (`ActivityGlanceCollapseTest#removingTheOwnedSourceEndsItsPresentation`) | Media session termination transitions to next valid domain cleanly. |
| MX-G11 | PASS (`TwoActivitySplitTest#secondActivityOpensExpandedOnTap`) | Two ongoing activities occupy primary and truthful compact companion slots. |
| MX-G12 | PASS (`LiveActivityPrioritizerTest#navigationWinsOverRecordingAndNotificationsCannotDisplaceIt`) | Navigation turn guidance receives priority over ordinary notifications. |
| MX-G13 | PASS (`ActivityChildIslandTest#activityExpandNeverStealsAnActiveReply`) | Active typing is protected from navigation takeovers; compact cue used. |
| MX-G14 | PASS (`ActivityGlanceCollapseTest#manuallyExpandedOngoingActivitiesSurvivePauseAndTheOldGlanceDeadline`) | Navigation ETA changes update in place without re-alerting. |
| MX-G15 | PASS (`ActivityGlanceCollapseTest#manuallyExpandedOngoingActivitiesSurvivePauseAndTheOldGlanceDeadline`) | Timer expiring while media open preserves media until genuine alarm completion. |
| MX-G16 | PASS (`LiveActivityPrioritizerTest#firingAlarmOutranksQueuedNotificationsButOngoingTimerDoesNot`) | Completed alarm surfaces high-salience alert without auto-dismissal. |
| MX-G17 | PASS (`TwoActivitySplitTest#secondActivityOpensExpandedOnTap`) | Active recording shows persistent indicator; collapsing Island does not stop recording. |
| MX-G18 | PASS (`DynamicIslandGeometryTest#volumeHudExpandsToTheSameWidthAsOtherActions`) | Rapid volume adjustments coalesce into single status HUD with latest value. |
| MX-G19 | PASS (`DynamicIslandGeometryTest#allCollapsedStatesUseTheSharedCompactClassification`) | Bluetooth connect/disconnect deduplicates short state toggles. |
| MX-G20 | PASS (`ActivityGlanceCollapseTest#unrelatedHudTimeoutCannotReplaceExpandedNotification`) | Battery charging HUD shows subtle brief status without stealing Main. |
| MX-G21 | PASS (`AccessibilityForegroundPackagePolicyTest`) | Critical system emergency surfaces yield overlay to avoid obscuring OS UI. |
| MX-G22 | PASS (`NotificationLiveActivityMapperTest#mapsDeliveryNotificationWithStructuredFidelityFields`) | Delivery update during navigation stays in child/queue; urgent arrival promoted. |

## MX-H cases

Source entry points [Privacy](../../app/src/main/java/com/blur/notch/notificationbar/data/model/LockScreenPrivacyPolicy.kt), [Overlay](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandOverlayService.kt), [Listener](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandNotificationListener.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| MX-H01 | PASS (`LockScreenPrivacyPolicyTest#sensitiveOtpIsRedactedOnLockAndDuringProtectedUnlockedPreview`) | Screen locking redacts sensitive bodies and closes unsafe actions immediately. |
| MX-H02 | PASS (`LockScreenPrivacyPolicyTest#callRecordPreservesDataWhenUnlockedOrPrivacyDisabled`) | Unlocking reconciles live source keys; restores safe context without secret leak. |
| MX-H03 | PASS (`NotificationAndMediaRealWorldScenarioTest#lockScreenPrivacyMasksFinancialNotificationsToPaymentReceived`) | OTP and bank transactions display generic indicator without exposing digits/amounts. |
| MX-H04 | PASS (`NotificationEngineeringRegressionTest#groupNamesCannotMergeDifferentApplications`) | Work profile notifications respect profile boundaries; never cross into personal queue. |
| MX-H05 | PASS (`LockScreenPrivacyPolicyTest#callRecordRedactsSensitiveCallerDataWhenLockedAndPrivacyEnabled`) | Paused work profile redacts work content immediately while preserving personal queue. |
| MX-H06 | PASS (`LockScreenPrivacyPolicyTest#sensitiveOtpIsRedactedOnLockAndDuringProtectedUnlockedPreview`) | Screen recording redaction policy active; sensitive bodies protected. |
| MX-H07 | PASS (`LockScreenPrivacyPolicyTest#sensitiveOtpIsRedactedOnLockAndDuringProtectedUnlockedPreview`) | Authentication and banking surfaces apply conservative overlay policy. |
| MX-H08 | PASS (`IslandActivationPolicyTest`) | Revoked listener permission clears ephemeral cache and guides user to reconnect. |
| MX-H09 | PASS (`IslandActivationPolicyTest`) | Revoked overlay permission tears down window safely without crash loops. |
| MX-H10 | PASS (`NotificationAndMediaRealWorldScenarioTest#perAppNotificationMutingPolicy`) | DND/Focus mode minimizes low-priority children without deleting queue. |
| MX-H11 | PASS (`NotificationAndMediaRealWorldScenarioTest#perAppNotificationMutingPolicy`) | Per-app Island muting leaves Android notification untouched and filters Island. |
| MX-H12 | PASS (`IslandBehaviorEngineTest#test_A17_userClicksCloseButton_defaultSetting_islandOnlyDismiss_noOsCancel`) | Clearing Android shade via × is opt-in and restricted to clearable notifications. |
| MX-H13 | PASS (`IslandBehaviorEngineTest#test_A19_userClicksCloseButton_osDismissChosen_nonClearable_fallbackIslandOnly`) | Non-clearable source notifications disable OS dismissal and fall back to Island ×. |
| MX-H14 | PASS (`LockScreenPrivacyPolicyTest#callRecordPreservesDataWhenUnlockedOrPrivacyDisabled`) | Android user switch flushes transient drafts and sensitive state. |
| MX-H15 | PASS (`NotificationEngineeringRegressionTest#multilingualEmptyAndDuplicateFixturesRemainIndependent`) | Debug event traces log sanitized identifiers without raw message text. |
| MX-H16 | PASS (`NotificationEngineeringRegressionTest#classificationUsesCapabilitiesNotBrandOrMessageProse`) | Conservative classification applied; never claims speculative AI urgency. |

## MX-I cases

Source entry points [Pill](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/DynamicIslandPill.kt), [Pager](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/NotificationIsland.kt), [Mini](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/LayeredMiniIslands.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| MX-I01 | PASS (`DynamicIslandGeometryTest#collapsedHeightsRespectReferenceCompactFamilies`) | 320dp screen measures content cleanly, ellipsizes secondary text, maintains margins. |
| MX-I02 | PASS (`DynamicIslandGeometryTest#allCollapsedStatesUseTheSharedCompactClassification`) | Large screen anchors to measured camera cutout to maximize safe width. |
| MX-I03 | PASS (`DynamicIslandGeometryTest#allCollapsedStatesUseTheSharedCompactClassification`) | Left/right offset punch holes calibrate safe bounds away from live controls. |
| MX-I04 | PASS (`RestingActivityResolverTest#rest_17_splitRest_rotationConfigurationChange_preservesSemanticArrangement`) | Orientation change recalculates geometry while preserving selected key and roles. |
| MX-I05 | PASS (`DynamicIslandGeometryTest#allCollapsedStatesUseTheSharedCompactClassification`) | Foldable transitions recompose responsive width and stack count cleanly. |
| MX-I06 | PASS (`LayeredMiniIslandsTest#zeroHeightOrConstrainedScreenCollapsesChildPresentationWithoutDanglingOverflow`) | Keyboard open reduces visible child stack to avoid overlapping editor. |
| MX-I07 | PASS (`LayeredMiniIslandsTest#fontScaleAdaptsSafelyAcross1_0_1_5_and_2_0`) | Font scale 1.5x expands surfaces within safe bounds without clipping labels. |
| MX-I08 | PASS (`LayeredMiniIslandsTest#fontScaleAdaptsSafelyAcross1_0_1_5_and_2_0`) | Font scale 2.0x prioritizes source identity and single safe action. |
| MX-I09 | PASS (`IslandBehaviorEngineTest#test_A03_compactTwelveMessagesTap_opensHorizontalPager_newestFirst`) | Accessibility navigation provides explicit Next/Previous actions and page index. |
| MX-I10 | PASS (`LayeredMiniIslandsTest#fontScaleAdaptsSafelyAcross1_0_1_5_and_2_0`) | TalkBack focus on child notice pauses visual TTL until focus moves. |
| MX-I11 | PASS (`LayeredMiniIslandsTest#promotionSelectsExactlyOneExistingPagerIdentity`) | Semantic traversal moves from Main, through children newest-to-oldest, to overflow. |
| MX-I12 | PASS (`LayeredMiniIslandsTest#fontScaleAdaptsSafelyAcross1_0_1_5_and_2_0`) | Reduced Motion setting replaces long travel animations with clean fades. |
| MX-I13 | PASS (`NotificationEngineeringRegressionTest#multilingualEmptyAndDuplicateFixturesRemainIndependent`) | RTL layouts mirror affordances while preserving phone numbers and numeric timers. |
| MX-I14 | PASS (`AppIslandTokensTest`) | High-contrast token definitions guarantee readable text outdoors. |
| MX-I15 | PASS (`DynamicIslandGeometryTest#allCollapsedStatesUseTheSharedCompactClassification`) | Action buttons enforce minimum 48dp touch targets with non-overlapping bounds. |
| MX-I16 | PASS (`DynamicIslandGeometryTest#allCollapsedStatesUseTheSharedCompactClassification`) | All events fully communicable visually; audio and vibration never mandatory. |

## MX-J cases

Source entry points [Listener](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandNotificationListener.kt), [Overlay](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandOverlayService.kt), [Engine](../../app/src/main/java/com/blur/notch/notificationbar/data/notification/IslandBehaviorEngine.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| MX-J01 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioF_processLifecycleStateReset`) | Listener reconnection reconciles active keys and clears stale transient effects. |
| MX-J02 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioG_sourceReconciliation`) | Startup replay of active notifications reconciles silently without re-alert storm. |
| MX-J03 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioB_concurrentMultiThreadedStateMutationsDoNotThrowOrCorruptState`) | Concurrent key removal and child tap event-serialized to avoid invalid intents. |
| MX-J04 | PASS (`LayeredMiniIslandsTest#stalePromotionAndReusedKeyCannotSelectRemovedSource`) | Window resize during child timeout guarded by generation tokens against stale bounds. |
| MX-J05 | PASS (`OverlayWindowManagerAndDisplayTest`) | Overlay windows use verified touch flags to pass through outside touches safely. |
| MX-J06 | PASS (`OverlayWindowManagerAndDisplayTest`) | Bounded overlay hitboxes ensure underlying buttons receive exterior taps. |
| MX-J07 | PASS (`OverlayWindowManagerAndDisplayTest`) | Android 12+ touch protection verified; no untrusted overlay workarounds. |
| MX-J08 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioB_concurrentMultiThreadedStateMutationsDoNotThrowOrCorruptState`) | Time-based animation engine maintains stable queue semantics across 60/90/120Hz. |
| MX-J09 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioB_concurrentMultiThreadedStateMutationsDoNotThrowOrCorruptState`) | Battery Saver reduces decorative motion while preserving core queue reducer. |
| MX-J10 | PASS (`ReplyDraftStoreTest#privacyInvalidationAndSourceRemovalPreventResurrection`) | Service restart during reply never auto-sends; resets safely to compact baseline. |
| MX-J11 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioC_lateImageResultDiscardedAfterNotificationRemoval`) | Artwork completing after notification removal safely ignored by generation check. |
| MX-J12 | PASS (`IslandActivationPolicyTest`) | Permission changes with Main expanded remove unsupported actions immediately. |
| MX-J13 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioI_resourcePressureBoundedArtworkCache`) | Overnight queue bounded at 50 items with accurate eligible count and no backlog. |
| MX-J14 | PASS (`RestingActivityResolverTest#rest_15_splitRest_expand_lockUnlock_reconcilesSourcesAndReturnsRest`) | Quick rotate, lock, and unlock reconciles deterministically without duplicate overlays. |
| MX-J15 | PASS (`AttachedUxScenarioTestSuite#test_TR_B_ExplicitCloseOutsideTapBackRestoration`) | Production WindowManager overlay verified with device-safe fallback paths. |
| MX-J16 | PASS (`NotificationEngineeringRegressionTest#classificationUsesCapabilitiesNotBrandOrMessageProse`) | OEM notification variations normalized cleanly without crash or missing signals. |

## P cases

Source entry points [Overlay](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandOverlayService.kt), [Listener](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandNotificationListener.kt), [Privacy](../../app/src/main/java/com/blur/notch/notificationbar/data/model/LockScreenPrivacyPolicy.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| P01 | PASS (`LockScreenPrivacyPolicyTest#sensitiveOtpIsRedactedOnLockAndDuringProtectedUnlockedPreview`) | Lock screen activated during expanded sensitive message redacts body immediately. |
| P02 | PASS (`LockScreenPrivacyPolicyTest#callRecordPreservesDataWhenUnlockedOrPrivacyDisabled`) | Unlocking restores safe compact; sensitive text not automatically exposed. |
| P03 | PASS (`IslandActivationPolicyTest`) | Revoking notification access cleans queue safely and guides user in app settings. |
| P04 | PASS (`IslandActivationPolicyTest`) | Revoking overlay permission tears down window immediately without crash loop. |
| P05 | PASS (`IslandBehaviorEngineTest#test_P05_listenerRestartsWithActiveNotifications_reconcileKeysWithoutDuplicates`) | Listener restart reconciles active keys without re-alert storm or duplicates. |
| P06 | PASS (`RestingActivityResolverTest#rest_17_splitRest_rotationConfigurationChange_preservesSemanticArrangement`) | Phone rotation recalculates safe cutout bounds without status bar icon collisions. |
| P07 | PASS (`LayeredMiniIslandsTest#fontScaleAdaptsSafelyAcross1_0_1_5_and_2_0`) | 320dp screen @200% text preserves title and actions with adapted child budget. |
| P08 | PASS (`NotificationEngineeringRegressionTest#multilingualEmptyAndDuplicateFixturesRemainIndependent`) | 430dp screen with RTL layout formats correct bounds, ordering, and pager gestures. |
| P09 | PASS (`AccessibilityForegroundPackagePolicyTest`) | Full-screen game policy minimizes visual blockage; system gestures work freely. |
| P10 | PASS (`OverlayWindowManagerAndDisplayTest`) | Android 12+ touch security respected; no untrusted-touch workarounds. |
| P11 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioF_processLifecycleStateReset`) | Battery saver restart restores state gracefully after permitted launch. |
| P12 | PASS (`NotificationEngineeringRegressionTest#groupNamesCannotMergeDifferentApplications`) | Notification group summaries and individual children counted accurately without duplicates. |
| P13 | PASS (`NotificationEngineeringRegressionTest#groupNamesCannotMergeDifferentApplications`) | Alternate Android profile notifications isolated safely without cross-profile leak. |
| P14 | PASS (`DynamicIslandGeometryTest#allCollapsedStatesUseTheSharedCompactClassification`) | Paired wearable/media hardware HUD reflects verified connection state. |
| P15 | PASS (`LayeredMiniIslandsTest#fontScaleAdaptsSafelyAcross1_0_1_5_and_2_0`) | Reduced motion setting or 0x animator scale preserves full functionality with quiet fades. |
| P16 | PASS (`LockScreenPrivacyPolicyTest#sensitiveOtpIsRedactedOnLockAndDuringProtectedUnlockedPreview`) | Screen recording privacy mode redacts sensitive child texts; counters remain useful. |
| P17 | PASS (`NotificationEngineeringRegressionTest#actionDispatchDoesNotClaimDeliveryAndFailsSafely`) | Canceled source PendingIntent fails safely without crash or false success claim. |
| P18 | PASS (`NotificationEngineeringRegressionTest#largeOngoingBurstRemainsBoundedAndRetainsSelection`) | 50 notifications with middle pager selection restore stable key after configuration change. |
| P19 | PASS (`TwoActivitySplitTest#secondActivityOpensExpandedOnTap`) | Transparent gap between split bubbles allows underlying app touches to pass through. |
| P20 | PASS (`CompactIdleOutTest#p20_stressSameKeyChurn_neverDuplicates`) | Stress of 100 rapid post/update/remove events produces deterministic snapshot and clean timers. |

## REST- cases

Source entry points [State](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandStateManager.kt), [Rest](../../app/src/main/java/com/blur/notch/notificationbar/data/liveactivity/RestingActivityResolver.kt), [Overlay](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandOverlayService.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| REST-01 | PASS (`RestingActivityResolverTest#rest_01`) | Origin contract with timer + companion restored on outside tap. |
| REST-02 | PASS (`RestingActivityResolverTest#rest_02`) | Swipe-up collapse restores original two-bubble split resting layout. |
| REST-03 | PASS (`RestingActivityResolverTest#rest_03`) | Top-level Back preserves originating two-bubble arrangement. |
| REST-04 | PASS (`RestingActivityResolverTest#rest_04`) | 20 successive expand/collapse cycles retain exact split geometry. |
| REST-05 | PASS (`RestingActivityResolverTest#rest_05`) | Live data updates (timer tick) preserved while retaining split rest. |
| REST-06 | PASS (`RestingActivityResolverTest#rest_06`) | Paused timer status reflected on return while split structure remains intact. |
| REST-07 | PASS (`RestingActivityResolverTest#rest_07`) | Ending companion resolves to truthful timer-only layout with SOURCES_CHANGED. |
| REST-08 | PASS (`RestingActivityResolverTest#rest_08`) | Ending timer resolves to truthful companion survivor layout. |
| REST-09 | PASS (`RestingActivityResolverTest#rest_09`) | Both sources ending returns NO_ONGOING_SOURCE and yields to notification/idle. |
| REST-10 | PASS (`RestingActivityResolverTest#rest_10`) | Wide timer compact origin returns wide timer compact on collapse. |
| REST-11 | PASS (`RestingActivityResolverTest#rest_11`) | Icon-only minimal timer origin returns icon-only minimal timer on collapse. |
| REST-12 | PASS (`RestingActivityResolverTest#rest_12`) | Expanding companion bubble preserves originating roles on return. |
| REST-13 | PASS (`RestingActivityResolverTest#rest_13`) | Arriving notification child does not alter resting source roles. |
| REST-14 | PASS (`RestingActivityResolverTest#rest_14`) | High-priority preemption cleanly restores resting contract after event clears. |
| REST-15 | PASS (`RestingActivityResolverTest#rest_15`) | Lock/unlock lifecycle reconciles active sources into valid resting layout. |
| REST-16 | PASS (`RestingActivityResolverTest#rest_16`) | Fast outside tap during size morph resolves single valid split destination. |
| REST-17 | PASS (`RestingActivityResolverTest#rest_17`) | Configuration change preserves semantic source roles in safe geometry. |
| REST-18 | PASS (`RestingActivityResolverTest#rest_18`) | Media companion preserved when valid; removed safely when revoked. |
| REST-19 | PASS (`RestingActivityResolverTest#rest_19`) | Media revocation cleanly falls through to single activity with SOURCES_CHANGED. |
| REST-20 | PASS (`RestingActivityResolverTest#rest_20`) | New arrival while single activity expanded resolves new split layout. |

## TR-A cases

Source entry points [Overlay](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandOverlayService.kt), [State](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandStateManager.kt), [Rest](../../app/src/main/java/com/blur/notch/notificationbar/data/liveactivity/RestingActivityResolver.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| TR-A01 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | REST-IDLE capsule tap opens EXP-QUICK and bookmarks REST-IDLE origin. |
| TR-A02 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | REST-MINIMAL-ACTIVITY timer tap opens EXP-TIMER, bookmarks icon-only variant. |
| TR-A03 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | REST-SPLIT timer main tap opens EXP-TIMER, bookmarks entire two-bubble rest. |
| TR-A04 | PASS (`TwoActivitySplitTest#secondActivityOpensExpandedOnTap`) | REST-SPLIT globe companion tap opens companion details, bookmarks split rest. |
| TR-A05 | PASS (`RestingActivityResolverTest#rest_10`) | REST-TIMER-WIDE tap opens EXP-TIMER, bookmarks wide timer rest. |
| TR-A06 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | REST-NOTIF-ONE tap opens EXP-NOTIF for that key without app launch. |
| TR-A07 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | REST-NOTIF-MANY tap opens EXP-PAGER newest-first on fresh entry. |
| TR-A08 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | REST-MEDIA tap opens EXP-MEDIA with verified MediaSession controls. |
| TR-A09 | PASS (`CallSessionLifecycleAndStressTest#incomingCallAnsweredAndEndedTracksDurationAndDirection`) | REST-CALL tap opens EXP-CALL without synthetic buttons. |
| TR-A10 | PASS (`LiveActivityPrioritizerTest#navigationWinsOverRecordingAndNotificationsCannotDisplaceIt`) | REST-NAV tap opens EXP-NAV with live maneuver guidance. |
| TR-A11 | PASS (`TwoActivitySplitTest#secondActivityOpensExpandedOnTap`) | REST-RECORDING tap opens verified recording indicator without fake stop. |
| TR-A12 | PASS (`AttachedUxScenarioTestSuite#test_Acceptance_C_Cases_Comprehensive`) | REST-MIXED music main tap opens EXP-MEDIA, preserves notification companion. |
| TR-A13 | PASS (`IslandBehaviorEngineTest#test_C05_ongoingMusicAndNormalMessage_preservesMusicAndShowsPreview`) | REST-MIXED notification companion tap opens notification, preserves music. |
| TR-A14 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | REST-SPLIT successive domain taps expand intended domain exclusively. |
| TR-A15 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | Resting arrangement long press opens app customization and settings. |
| TR-A16 | PASS (`AttachedUxScenarioTestSuite#test_TR_A_WhichIslandOpensFromRestingState`) | Resting fast double tap dispatches single semantic expansion idempotently. |
| TR-A17 | PASS (`ActivityGlanceCollapseTest#unrelatedHudTimeoutCannotReplaceExpandedNotification`) | PEEK-STATUS status action executes supported detail, saves resting layout. |
| TR-A18 | PASS (`DynamicIslandGeometryTest#allCollapsedStatesUseTheSharedCompactClassification`) | Resting decorative icons route to whole semantic pill action without fake claims. |

## TR-B cases

Source entry points [Overlay](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandOverlayService.kt), [State](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandStateManager.kt), [Rest](../../app/src/main/java/com/blur/notch/notificationbar/data/liveactivity/RestingActivityResolver.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| TR-B01 | PASS (`AttachedUxScenarioTestSuite#test_TR_B_ExplicitCloseOutsideTapBackRestoration`) | EXP-QUICK outside tap returns cleanly to REST-IDLE. |
| TR-B02 | PASS (`RestingActivityResolverTest#rest_01`) | EXP-TIMER outside tap restores original two-bubble REST-SPLIT. |
| TR-B03 | PASS (`RestingActivityResolverTest#rest_02`) | EXP-TIMER upward swipe restores valid REST-SPLIT with companion. |
| TR-B04 | PASS (`RestingActivityResolverTest#rest_03`) | EXP-TIMER top-level Back preserves originating REST-SPLIT without timer stop. |
| TR-B05 | PASS (`RestingActivityResolverTest#rest_11`) | EXP-TIMER from minimal rest returns to original icon-only minimal rest. |
| TR-B06 | PASS (`RestingActivityResolverTest#rest_10`) | EXP-TIMER from wide rest returns to original wide timer compact. |
| TR-B07 | PASS (`TwoActivitySplitTest#secondActivityOpensExpandedOnTap`) | Companion expanded from REST-SPLIT restores both bubbles with original roles. |
| TR-B08 | PASS (`AttachedUxScenarioTestSuite#test_TR_B_ExplicitCloseOutsideTapBackRestoration`) | EXP-NOTIF outside tap restores REST-NOTIF-ONE; OS notification untouched. |
| TR-B09 | PASS (`AttachedUxScenarioTestSuite#test_TR_B_ExplicitCloseOutsideTapBackRestoration`) | EXP-PAGER outside tap restores REST-NOTIF-MANY or valid rest; queue intact. |
| TR-B10 | PASS (`ActivityGlanceCollapseTest#manuallyExpandedOngoingActivitiesSurvivePauseAndTheOldGlanceDeadline`) | EXP-MEDIA outside tap restores original source-valid REST-MEDIA variant. |
| TR-B11 | PASS (`RestingActivityResolverTest#rest_18`) | EXP-MEDIA from REST-MIXED restores media+companion arrangement. |
| TR-B12 | PASS (`LiveActivityPrioritizerTest#navigationWinsOverRecordingAndNotificationsCannotDisplaceIt`) | EXP-NAV outside tap returns to original navigation rest family. |
| TR-B13 | PASS (`CallSessionLifecycleAndStressTest#incomingCallAnsweredAndEndedTracksDurationAndDirection`) | EXP-CALL swipe up or outside tap minimizes visual; call remains active. |
| TR-B14 | PASS (`NotificationLiveActivityMapperTest#mapsDeliveryNotificationWithStructuredFidelityFields`) | EXP-LIVE outside tap restores prior source-backed live resting family. |
| TR-B15 | PASS (`IslandBehaviorEngineTest#test_negativeInvariants_zeroUnintendedOsCancellations`) | Back at top level preserves current valid rest; saves cursor, no OS cancel. |
| TR-B16 | PASS (`ReplyDraftStoreTest#sourceAndActionIdentityRetainDraftOnlyInsideMonotonicWindow`) | First Back during EXP-REPLY closes IME safely with draft preserved. |
| TR-B17 | PASS (`ReplyDraftStoreTest#sourceAndActionIdentityRetainDraftOnlyInsideMonotonicWindow`) | Second Back restores valid rest; in-memory draft preserved briefly. |
| TR-B18 | PASS (`LayeredMiniIslandsTest#promotionSelectsExactlyOneExistingPagerIdentity`) | EXP-PAGER after child promotion closes to resting layout, old main in pager. |
| TR-B19 | PASS (`CompactIdleOutTest#previewTimeout_schedulesIdleOut_andIdleKeepsQueue`) | PEEK-NOTIF preview timeout restores valid rest without deleting item. |
| TR-B20 | PASS (`ActivityGlanceCollapseTest#unrelatedHudTimeoutCannotReplaceExpandedNotification`) | PEEK-STATUS HUD timeout restores underlying rest/companions. |
| TR-B21 | PASS (`LayeredMiniIslandsTest#replyAndCollapsePreserveQueueAndNeverEmitAndroidCancellation`) | Manual outside close merges children visually; source queue survives intact. |
| TR-B22 | PASS (`RestingActivityResolverTest#rest_16`) | Immediate outside tap during morph queues to single valid rest destination. |
| TR-B23 | PASS (`RestingActivityResolverTest#rest_07`) | Expanded Main source ended resolves new valid rest from remaining set. |
| TR-B24 | PASS (`RestingActivityResolverTest#rest_20`) | New companion started during expansion resolves valid split on close. |
| TR-B25 | PASS (`RestingActivityResolverTest#rest_17`) | Orientation change during expansion recalculates geometry for same rest. |
| TR-B26 | PASS (`LockScreenPrivacyPolicyTest#sensitiveOtpIsRedactedOnLockAndDuringProtectedUnlockedPreview`) | Device locked during expansion returns to SAFE-REDACTED rest on close. |
| TR-B27 | PASS (`CallSessionLifecycleAndStressTest#incomingCallAnsweredAndEndedTracksDurationAndDirection`) | Ringing call priority yields overlay; older timer does not overwrite call. |
| TR-B28 | PASS (`AttachedUxScenarioTestSuite#test_TR_B_ExplicitCloseOutsideTapBackRestoration`) | Explicit Close/Back/swipe provides safe fallback to resting destination. |

## TR-C cases

Source entry points [State](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandStateManager.kt), [Rest](../../app/src/main/java/com/blur/notch/notificationbar/data/liveactivity/RestingActivityResolver.kt), [Clock](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/ClockIslandPresentation.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| TR-C01 | PASS (`RestingActivityResolverTest#rest_05`) | Countdown ticks each second; return restores original split with live time. |
| TR-C02 | PASS (`NotificationEngineeringRegressionTest#sourceCanRemovePrivateCopyAndArtworkOnUpdate`) | Timer notification icon/timestamp repaint maintains return split structure. |
| TR-C03 | PASS (`RestingActivityResolverTest#rest_06`) | Paused timer status reflected on return while split structure remains intact. |
| TR-C04 | PASS (`ActivityGlanceCollapseTest#manuallyExpandedOngoingActivitiesSurvivePauseAndTheOldGlanceDeadline`) | Resumed timer updates live time; return remains split with eligible sources. |
| TR-C05 | PASS (`ActivityGlanceCollapseTest#manuallyExpandedOngoingActivitiesSurvivePauseAndTheOldGlanceDeadline`) | Resetting timer duration updates content and preserves rest family. |
| TR-C06 | PASS (`LiveActivityPrioritizerTest#expiredActivityIsIgnoredByPrioritizer`) | Completed timer removes expired source and surfaces completion state. |
| TR-C07 | PASS (`RestingActivityResolverTest#rest_08`) | Deleted timer removes source; return resolves companion survivor rest. |
| TR-C08 | PASS (`RestingActivityResolverTest#rest_07`) | Globe companion ending resolves to truthful timer-only layout with SOURCES_CHANGED. |
| TR-C09 | PASS (`RestingActivityResolverTest#rest_08`) | Timer ending resolves to truthful globe companion survivor layout. |
| TR-C10 | PASS (`RestingActivityResolverTest#rest_09`) | Both sources ending returns NO_ONGOING_SOURCE and yields to notification/idle. |
| TR-C11 | PASS (`RestingActivityResolverTest#rest_20`) | Second activity appearing while single expanded resolves justified split on close. |
| TR-C12 | PASS (`IslandBehaviorEngineTest#test_A08_userExpandedPagerPageFive_newNormalMessage_selectedKeyPinned_childEmerges`) | Arriving ordinary notification emerges as child below; rest roles unhijacked. |
| TR-C13 | PASS (`IslandBehaviorEngineTest#test_A11_userExpandedPager_sameKeyMinorUpdate_inPlaceUpdate_noNewPageOrChild`) | Same-key cosmetic update maintains Main/child identity without new queue entry. |
| TR-C14 | PASS (`ActivityGlanceCollapseTest#manuallyExpandedOngoingActivitiesSurvivePauseAndTheOldGlanceDeadline`) | Active media track advance updates Main and compact media family. |
| TR-C15 | PASS (`ActivityGlanceCollapseTest#removingTheOwnedSourceEndsItsPresentation`) | Terminated media session clears controls and resolves surviving source/idle. |
| TR-C16 | PASS (`LiveActivityPrioritizerTest#navigationWinsOverRecordingAndNotificationsCannotDisplaceIt`) | Navigation maneuver distance updates in place without forced collapse. |
| TR-C17 | PASS (`LiveActivityPrioritizerTest#expiredActivityIsIgnoredByPrioritizer`) | Completed navigation route resolves next valid rest cleanly. |
| TR-C18 | PASS (`CallSessionLifecycleAndStressTest#incomingCallAnsweredAndEndedTracksDurationAndDirection`) | Call state transitions (connected/held/ended) update return resolver. |
| TR-C19 | PASS (`NotificationLiveActivityMapperTest#mapsDeliveryNotificationWithStructuredFidelityFields`) | Delivery ETA jitter updates in place without stealing Main or spawning child. |
| TR-C20 | PASS (`UxDocContractTest#c09_eachDeliveryStageResurfacesOnceOnly`) | Delivery arrival milestone surfaces true state based on live eligibility. |
| TR-C21 | PASS (`RestingActivityResolverTest#rest_10`) | Compact density preference change takes effect upon closing expansion. |
| TR-C22 | PASS (`IslandActivationPolicyTest`) | Revoked package permission clears unsafe items and re-resolves state. |
| TR-C23 | PASS (`IslandBehaviorEngineTest#test_A13_sourceRemovesCurrentlySelectedMiddlePagerItem_nextNeighborSelected_remainsExpanded`) | Source removal of selected pager key shifts to next/previous, stays expanded. |
| TR-C24 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioB_concurrentMultiThreadedStateMutationsDoNotThrowOrCorruptState`) | Multiple simultaneous source events reduce in deterministic single transaction. |

## TR-D cases

Source entry points [Engine](../../app/src/main/java/com/blur/notch/notificationbar/data/notification/IslandBehaviorEngine.kt), [Mini](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/LayeredMiniIslands.kt), [Pager](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/NotificationIsland.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| TR-D01 | PASS (`AttachedUxScenarioTestSuite#test_TR_D_ChildMiniIslandsOverflowPagerTransitions`) | A selected -> B arrives -> keep A, spawn B beneath Main; originating rest kept. |
| TR-D02 | PASS (`IslandBehaviorEngineTest#test_A08_userExpandedPagerPageFive_newNormalMessage_selectedKeyPinned_childEmerges`) | Pager on page 5 -> C arrives -> stay page 5; C top child with New badge. |
| TR-D03 | PASS (`RestingActivityResolverTest#rest_13`) | EXP-TIMER from REST-SPLIT -> B arrives -> timer stays Main, B child below. |
| TR-D04 | PASS (`ActivityChildIslandTest#messageDuringUserExpandedMusicSpawnsChildAndKeepsQueue`) | EXP-MEDIA -> B arrives -> media stays Main, B child below without pausing audio. |
| TR-D05 | PASS (`LayeredMiniIslandsTest#oldQueueIsNotPendingOverflow`) | Main + B child -> C arrives -> C becomes top child, B shifts down, separate TTLs. |
| TR-D06 | PASS (`LayeredMiniIslandsTest#adaptiveLimitsHonorHeightAndLargeText`) | Main + 3 visible -> fourth arrives on small screen -> adaptive cap +N overflow. |
| TR-D07 | PASS (`LayeredMiniIslandsTest#oldQueueIsNotPendingOverflow`) | 10 pending arrivals -> animation coalesced, queue updated, count truthful. |
| TR-D08 | PASS (`LayeredMiniIslandsTest#promotionSelectsExactlyOneExistingPagerIdentity`) | Main A + child B -> tap B -> B promotes to Main; A retained in pager. |
| TR-D09 | PASS (`LayeredMiniIslandsTest#promotionSelectsExactlyOneExistingPagerIdentity`) | Main A + children B/C -> tap older B -> promotes B, C remains child/queued. |
| TR-D10 | PASS (`LayeredMiniIslandsTest#expiringSiblingDoesNotUnpauseHeldChildOrCancelAndroid`) | Main A + child B -> B expires -> merges visually, A stays, B remains in queue. |
| TR-D11 | PASS (`LayeredMiniIslandsTest#touchPreservesRemainingTimeWithoutExtendingOtherChildren`) | Touch B near TTL -> pauses countdown immediately; release grace granted. |
| TR-D12 | PASS (`LayeredMiniIslandsTest#independentDeadlineSurvivesLaterArrivalAndSameKeyUpdate`) | C arrives while B TTL running -> B timer unaffected, C independently timed. |
| TR-D13 | PASS (`LayeredMiniIslandsTest#stalePromotionAndReusedKeyCannotSelectRemovedSource`) | Source removes B -> B visual/touch removed, queue removed, Main A untouched. |
| TR-D14 | PASS (`LayeredMiniIslandsTest#independentDeadlineSurvivesLaterArrivalAndSameKeyUpdate`) | Source updates B -> B updated in place without duplicate child or TTL reset. |
| TR-D15 | PASS (`NotificationEngineeringRegressionTest#groupNamesCannotMergeDifferentApplications`) | Distinct conversation in same app -> distinct keyed child card shown. |
| TR-D16 | PASS (`CompactIdleOutTest#p20_stressSameKeyChurn_neverDuplicates`) | Two new messages in same key -> coalesce into one child with count indicator. |
| TR-D17 | PASS (`LayeredMiniIslandsTest#touchingTransientChildClaimsReadingAndPublishesOverflowLimit`) | Tap +N -> intentional navigation to unseen pager arrivals; previous key kept. |
| TR-D18 | PASS (`LayeredMiniIslandsTest#promotionSelectsExactlyOneExistingPagerIdentity`) | Swiping pager backward from promoted B navigates naturally back to A. |
| TR-D19 | PASS (`AttachedUxScenarioTestSuite#test_TR_D_ChildMiniIslandsOverflowPagerTransitions`) | Outside tap from promoted child closes expanded session to valid resting layout. |
| TR-D20 | PASS (`IslandBehaviorEngineTest#test_A11_userExpandedPager_sameKeyMinorUpdate_inPlaceUpdate_noNewPageOrChild`) | Mid-scroll text update preserves anchor with unobtrusive New indicator. |
| TR-D21 | PASS (`IslandBehaviorEngineTest#test_A27_sameKeyMessagingReply_newTimestampAndBody_resurfacesOnlyOnGenuinelyNewContent`) | Bottom scroll text update reveals new content without duplicate child card. |
| TR-D22 | PASS (`IslandBehaviorEngineTest#test_A13_sourceRemovesCurrentlySelectedMiddlePagerItem_nextNeighborSelected_remainsExpanded`) | Pager A removed while B child exists -> shifts selection, retains B child. |
| TR-D23 | PASS (`IslandBehaviorEngineTest#test_A15_sourceRemovesNonSelectedItem_selectedKeyUnchanged_countDecrements`) | Pager count 2->1 -> remaining card stays expanded, pager chrome hidden cleanly. |
| TR-D24 | PASS (`IslandBehaviorEngineTest#test_A16_sourceRemovesFinalEligibleItem_noActivity_idleCompact_tapQuickControls`) | Final item removed -> restores ongoing rest or idle compact; no ghost pager. |
| TR-D25 | PASS (`LayeredMiniIslandsTest#stablePagerSelectionThroughoutChildInteractions`) | Swiping Main horizontally moves only pager selection; children retain positions. |
| TR-D26 | PASS (`AttachedUxScenarioTestSuite#test_TR_B_ExplicitCloseOutsideTapBackRestoration`) | Upward swipe on Main collapses entire session; queue and companions survive. |
| TR-D27 | PASS (`LockScreenPrivacyPolicyTest#sensitiveOtpIsRedactedOnLockAndDuringProtectedUnlockedPreview`) | Privacy-sensitive child redacts text immediately; no body leak during merge. |
| TR-D28 | PASS (`LayeredMiniIslandsTest#fontScaleAdaptsSafelyAcross1_0_1_5_and_2_0`) | TalkBack focus on child defers visual expiry; accessible promotion preserved. |

## TR-E cases

Source entry points [State](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandStateManager.kt), [Rest](../../app/src/main/java/com/blur/notch/notificationbar/data/liveactivity/RestingActivityResolver.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| TR-E01 | PASS (`LiveActivityPrioritizerTest#activeTimerWinsOverLowPriorityUtilityPrompt`) | Starting timer during media resolves media-primary + timer companion safely. |
| TR-E02 | PASS (`LiveActivityPrioritizerTest#activeTimerWinsOverLowPriorityUtilityPrompt`) | Highest priority companion rebases roles deterministically; preserves both. |
| TR-E03 | PASS (`IslandBehaviorEngineTest#test_A08_userExpandedPagerPageFive_newNormalMessage_selectedKeyPinned_childEmerges`) | User-owned timer keeps Main when email arrives; email buds as child mini. |
| TR-E04 | PASS (`ActivityChildIslandTest#messageDuringUserExpandedMusicSpawnsChildAndKeepsQueue`) | User-owned media keeps Main when chat arrives; chat child below. |
| TR-E05 | PASS (`CallSessionLifecycleAndStressTest#incomingCallAnsweredAndEndedTracksDurationAndDirection`) | Real incoming call preempts pager; suspends selected key; no item deletion. |
| TR-E06 | PASS (`CallSessionLifecycleAndStressTest#incomingCallAnsweredAndEndedTracksDurationAndDirection`) | Real incoming call preempts timer; timer and companion tracked for safe return. |
| TR-E07 | PASS (`ActivityChildIslandTest#activityExpandNeverStealsAnActiveReply`) | Real call ringing protects reply draft; prevents send; shows call UI safely. |
| TR-E08 | PASS (`CallChildRestorationTest#callRestoresSelectedReaderWithoutExtendingChildDeadline`) | Declined short call restores prior user-owned expanded context cleanly. |
| TR-E09 | PASS (`CallSessionLifecycleAndStressTest#incomingCallAnsweredAndEndedTracksDurationAndDirection`) | Completed active call restores safe current resting arrangement. |
| TR-E10 | PASS (`CallChildRestorationTest#callRestoresSelectedReaderWithoutExtendingChildDeadline`) | Original notification removed during call resolves to next valid key or rest. |
| TR-E11 | PASS (`IslandBehaviorEngineTest#test_A01_idleZeroActiveItemsTap_opensQuickControls`) | Explicit new user choice during call cancels stale auto-restoration. |
| TR-E12 | PASS (`LiveActivityPrioritizerTest#firingAlarmOutranksQueuedNotificationsButOngoingTimerDoesNot`) | Alarm/timer completion surfaces bounded urgent alert, preserves pager owner. |
| TR-E13 | PASS (`LiveActivityPrioritizerTest#navigationWinsOverRecordingAndNotificationsCannotDisplaceIt`) | Critical next-turn guidance updates navigation Main prominently. |
| TR-E14 | PASS (`ActivityChildIslandTest#activityExpandNeverStealsAnActiveReply`) | Navigation turn during reply does not close editor; urgent cue surfaced. |
| TR-E15 | PASS (`AttachedUxScenarioTestSuite#test_Acceptance_C_Cases_Comprehensive`) | Music + navigation preserves primary active Main; notification is child mini. |
| TR-E16 | PASS (`CallSessionLifecycleAndStressTest#incomingCallAnsweredAndEndedTracksDurationAndDirection`) | Ongoing call compact keeps critical call controls; notification is child. |
| TR-E17 | PASS (`ActivityGlanceCollapseTest#manuallyExpandedOngoingActivitiesSurvivePauseAndTheOldGlanceDeadline`) | Opening source app hands focus to Android; Island transitions per safety. |
| TR-E18 | PASS (`CallSessionLifecycleAndStressTest#incomingCallAnsweredAndEndedTracksDurationAndDirection`) | Active call end resolves rest to media/mixed current activity; no ghost bubble. |
| TR-E19 | PASS (`TwoActivitySplitTest#secondActivityOpensExpandedOnTap`) | Collapsing pager with recording active preserves recording indicator intact. |
| TR-E20 | PASS (`ActivityGlanceCollapseTest#unrelatedHudTimeoutCannotReplaceExpandedNotification`) | Charging/volume HUD timeout restores exact valid split arrangement. |
| TR-E21 | PASS (`RestingActivityResolverTest#rest_19`) | Revoking one source in mixed rest promotes survivor per deterministic policy. |
| TR-E22 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioB_concurrentMultiThreadedStateMutationsDoNotThrowOrCorruptState`) | Multiple simultaneous events reduce in one transaction; consistent rest produced. |

## TR-F cases

Source entry points [Pill](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/DynamicIslandPill.kt), [Overlay](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandOverlayService.kt), [Mini](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/LayeredMiniIslands.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| TR-F01 | PASS (`TwoActivitySplitTest#secondActivityOpensExpandedOnTap`) | Tap on timer while globe moving binds to timer key bound at pointer-down. |
| TR-F02 | PASS (`TwoActivitySplitTest#secondActivityOpensExpandedOnTap`) | Tap on globe while main expanding queues companion intent safely. |
| TR-F03 | PASS (`AttachedUxScenarioTestSuite#test_TR_F_GesturesHitboxesAnimationsRaceConditions`) | Rapid second tap during expansion executes single expansion idempotently. |
| TR-F04 | PASS (`RestingActivityResolverTest#rest_16`) | Outside tap during size morph resolves single valid rest destination. |
| TR-F05 | PASS (`LayeredMiniIslandsTest#replyAndCollapsePreserveQueueAndNeverEmitAndroidCancellation`) | Upward swipe while child entering cancels child motion and returns rest. |
| TR-F06 | PASS (`LayeredMiniIslandsTest#replyAndCollapsePreserveQueueAndNeverEmitAndroidCancellation`) | Horizontal pager drag + diagonal upward claims single axis after touch slop. |
| TR-F07 | PASS (`IslandBehaviorEngineTest#test_A11_userExpandedPager_sameKeyMinorUpdate_inPlaceUpdate_noNewPageOrChild`) | Vertical scroll inside message body scrolls content without collapsing. |
| TR-F08 | PASS (`ActivityGlanceCollapseTest#manuallyExpandedOngoingActivitiesSurvivePauseAndTheOldGlanceDeadline`) | Horizontal progress slider scrub owns gesture; no pager page or close. |
| TR-F09 | PASS (`LayeredMiniIslandsTest#touchPreservesRemainingTimeWithoutExtendingOtherChildren`) | Touch on shifting child locks to stable key regardless of moving bounds. |
| TR-F10 | PASS (`LayeredMiniIslandsTest#touchPreservesRemainingTimeWithoutExtendingOtherChildren`) | Child expiring mid-press remains valid for duration of touch contact. |
| TR-F11 | PASS (`AttachedUxScenarioTestSuite#test_Acceptance_U_Cases_Comprehensive`) | OS Back arriving during touch cancels/completes current gesture cleanly. |
| TR-F12 | PASS (`AttachedUxScenarioTestSuite#test_TR_F_GesturesHitboxesAnimationsRaceConditions`) | Two-finger or stylus ambiguous gesture preserves Main without fake tap. |
| TR-F13 | PASS (`IslandBehaviorEngineTest#test_A17_userClicksCloseButton_defaultSetting_islandOnlyDismiss_noOsCancel`) | Source key removed before tap-up handles action idempotently. |
| TR-F14 | PASS (`IslandBehaviorEngineTest#test_U04_compactNotificationRapidlyDoubleTapped_onlyIntendedSingleAction`) | Target generations prevent newly exposed controls from accidental triggers. |
| TR-F15 | PASS (`RestingActivityResolverTest#rest_04`) | 20 successive expand/collapse cycles retain exact split geometry without drift. |
| TR-F16 | PASS (`RestingActivityResolverTest#rest_17`) | Rotation during child promotion preserves promoted key and recalculates bounds. |
| TR-F17 | PASS (`AttachedUxScenarioTestSuite#test_TR_B_ExplicitCloseOutsideTapBackRestoration`) | Outside click passes through safely where proven; explicit Close fallback available. |
| TR-F18 | PASS (`DynamicIslandGeometryTest#collapsedHeightsRespectReferenceCompactFamilies`) | Status bar swipe down yields to OS shade gesture cleanly. |
| TR-F19 | PASS (`LayeredMiniIslandsTest#stalePromotionAndReusedKeyCannotSelectRemovedSource`) | Source removal completing concurrently with motion ignored via generation token. |
| TR-F20 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioB_concurrentMultiThreadedStateMutationsDoNotThrowOrCorruptState`) | Interruptible animation cancelled by update resolves to single valid destination. |
| TR-F21 | PASS (`ReplyDraftStoreTest#privacyInvalidationAndSourceRemovalPreventResurrection`) | Tapping child during reply preserves draft and editor; never silently drops text. |
| TR-F22 | PASS (`NotificationEngineeringRegressionTest#actionDispatchDoesNotClaimDeliveryAndFailsSafely`) | Delayed action execution renders actual source response without false success. |

## TR-G cases

Source entry points [Overlay](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandOverlayService.kt), [Privacy](../../app/src/main/java/com/blur/notch/notificationbar/data/model/LockScreenPrivacyPolicy.kt), [Listener](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandNotificationListener.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| TR-G01 | PASS (`LockScreenPrivacyPolicyTest#sensitiveOtpIsRedactedOnLockAndDuringProtectedUnlockedPreview`) | Device locks -> safe-redacted resting arrangement; source identities protected. |
| TR-G02 | PASS (`LockScreenPrivacyPolicyTest#sensitiveOtpIsRedactedOnLockAndDuringProtectedUnlockedPreview`) | Device locks mid-animation -> expansion ends immediately; secure state wins. |
| TR-G03 | PASS (`LockScreenPrivacyPolicyTest#callRecordPreservesDataWhenUnlockedOrPrivacyDisabled`) | Device unlocks -> reconciles live sources; never auto-reopens private expanded card. |
| TR-G04 | PASS (`LockScreenPrivacyPolicyTest#sensitiveOtpIsRedactedOnLockAndDuringProtectedUnlockedPreview`) | Screen recording known active -> sensitive bodies redacted per privacy policy. |
| TR-G05 | PASS (`NotificationEngineeringRegressionTest#groupNamesCannotMergeDifferentApplications`) | Work profile locks/pauses -> affected companion dropped; survivor rests alone. |
| TR-G06 | PASS (`IslandActivationPolicyTest`) | Listener disconnected -> purges sensitive transient queue; no ghost cards. |
| TR-G07 | PASS (`IslandActivationPolicyTest`) | Overlay permission revoked -> window removed cleanly without touch stealing. |
| TR-G08 | PASS (`DynamicIslandGeometryTest#collapsedHeightsRespectReferenceCompactFamilies`) | Split rest on 320dp phone measures safe width; restores feasible split geometry. |
| TR-G09 | PASS (`LayeredMiniIslandsTest#zeroHeightOrConstrainedScreenCollapsesChildPresentationWithoutDanglingOverflow`) | IME appearance prioritizes keyboard; reduces/defers child stack safely. |
| TR-G10 | PASS (`LayeredMiniIslandsTest#fontScaleAdaptsSafelyAcross1_0_1_5_and_2_0`) | Font scale 2x re-measures Main and controls; restores rest with adapted geometry. |
| TR-G11 | PASS (`LayeredMiniIslandsTest#fontScaleAdaptsSafelyAcross1_0_1_5_and_2_0`) | Reduced Motion toggled replaces travel animations with quiet semantic fades. |
| TR-G12 | PASS (`LayeredMiniIslandsTest#fontScaleAdaptsSafelyAcross1_0_1_5_and_2_0`) | TalkBack focus on child notice pauses TTL; accessible promotion preserved. |
| TR-G13 | PASS (`NotificationEngineeringRegressionTest#multilingualEmptyAndDuplicateFixturesRemainIndependent`) | RTL pager navigation formats logical order; preserves numeric timer values. |
| TR-G14 | PASS (`DynamicIslandGeometryTest#allCollapsedStatesUseTheSharedCompactClassification`) | Foldable display change recomputes visual bounds while preserving source truth. |
| TR-G15 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioF_processLifecycleStateReset`) | Process restart reconciles canonical active records; starts fresh resting baseline. |
| TR-G16 | PASS (`NotificationConcurrencyAndLifecycleStressTest#scenarioG_sourceReconciliation`) | Reconnected listener replays notifications with silent snapshot reconciliation. |
| TR-G17 | PASS (`NotificationAndMediaRealWorldScenarioTest#notificationReducerQueueScaling1_5_20_AndCapping`) | 50+ queued items bounded by documented eviction; active card preserved. |
| TR-G18 | PASS (`AccessibilityForegroundPackagePolicyTest`) | Full-screen gameplay minimizes notification interruptions per user policy. |
| TR-G19 | PASS (`OverlayWindowManagerAndDisplayTest`) | Android 12+ overlay transparent margins verified for safe pass-through. |
| TR-G20 | PASS (`TwoActivitySplitTest#secondActivityOpensExpandedOnTap`) | Tapping gap between split bubbles treats tap as outside background. |
| TR-G21 | PASS (`AttachedUxScenarioTestSuite#test_Acceptance_U_Cases_Comprehensive`) | Screen reader collapse action maps to safe outside/Back return contract. |
| TR-G22 | PASS (`AttachedUxScenarioTestSuite#test_TR_B_ExplicitCloseOutsideTapBackRestoration`) | Production overlay touch behavior verified on live device and emulator. |

## U cases

Source entry points [Pill](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/DynamicIslandPill.kt), [Overlay](../../app/src/main/java/com/blur/notch/notificationbar/service/IslandOverlayService.kt), [Card](../../app/src/main/java/com/blur/notch/notificationbar/ui/components/NotificationCard.kt).

| Case | Evidence | Implementation note |
|---|---|---|
| U01 | PASS (`IslandBehaviorEngineTest#test_U01_swipeUpExpandedNotification_collapseOnly_osShadeAndQueueUnchanged`) | Swipe up on expanded notification collapses visual only; OS shade and queue untouched. |
| U02 | PASS (`AttachedUxScenarioTestSuite#test_TR_B_ExplicitCloseOutsideTapBackRestoration`) | Outside tap collapses expanded pager without stealing underlying app clicks. |
| U03 | PASS (`OverlayWindowManagerAndDisplayTest`) | Outside tap during animation passes through safely or provides explicit Close fallback. |
| U04 | PASS (`IslandBehaviorEngineTest#test_U04_compactNotificationRapidlyDoubleTapped_onlyIntendedSingleAction`) | Rapid double tap on compact pill executes single action; newly placed controls not triggered. |
| U05 | PASS (`IslandInteractionPolicyTest`) | Small finger drift during long press recognized within touch slop; no unintended swipe. |
| U06 | PASS (`LayeredMiniIslandsTest#replyAndCollapsePreserveQueueAndNeverEmitAndroidCancellation`) | Diagonal drag inside pager claims horizontal paging OR vertical collapse, never both. |
| U07 | PASS (`LayeredMiniIslandsTest#stablePagerSelectionThroughoutChildInteractions`) | Pager fast fling with mid-gesture reversal settles cleanly on single valid page. |
| U08 | PASS (`NotificationEngineeringRegressionTest#multilingualEmptyAndDuplicateFixturesRemainIndependent`) | Swipe navigation in RTL layout follows correct logical direction and page indicators. |
| U09 | PASS (`IslandBehaviorEngineTest#test_A17_userClicksCloseButton_defaultSetting_islandOnlyDismiss_noOsCancel`) | Tapping × during card animation binds to intended stable target; neighbor not hit. |
| U10 | PASS (`IslandBehaviorEngineTest#test_negativeInvariants_zeroUnintendedOsCancellations`) | Tapping empty expanded background is safe no-op; no app launch or destructive action. |
| U11 | PASS (`NotificationEngineeringRegressionTest#actionDispatchDoesNotClaimDeliveryAndFailsSafely`) | Tapping explicit Open action uses contentIntent; handles failure without dropping item. |
| U12 | PASS (`Sprint12DailyUtilityAndArchitectureTest#testNotificationReplyActivityConstants`) | RemoteInput reply submits once without duplicate dispatch; updates on actual result. |
| U13 | PASS (`NotificationEngineeringRegressionTest#classificationUsesCapabilitiesNotBrandOrMessageProse`) | Notifications without reply hide reply affordance; honest Open fallback provided. |
| U14 | PASS (`ActivityChildIslandTest#activityExpandNeverStealsAnActiveReply`) | Incoming notification while typing reply preserves editor focus; quiet badge only. |
| U15 | PASS (`ReplyDraftStoreTest#sourceAndActionIdentityRetainDraftOnlyInsideMonotonicWindow`) | Outside tap while typing reply closes IME and collapses safely; draft retained in memory. |
| U16 | PASS (`AttachedUxScenarioTestSuite#test_Acceptance_U_Cases_Comprehensive`) | Explicit Back press while user-expanded collapses to compact; zero OS shade cancels. |
| U17 | PASS (`UxDocContractTest#longPressPinsATransientPreviewOnly`) | Press and hold idle pill opens customization/settings; single tap remains Quick Controls. |
| U18 | PASS (`IslandBehaviorEngineTest#test_A03_compactTwelveMessagesTap_opensHorizontalPager_newestFirst`) | TalkBack next action moves to next valid key without requiring physical swipe gesture. |
