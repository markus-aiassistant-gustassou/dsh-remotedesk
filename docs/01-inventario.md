# Etapa 2. Inventário completo e mapa de arquitetura

Gerado por script a partir do APK congelado e da saída do JADX em `jadx-out`, para os números serem reproduzíveis.

## Manifesto

1. Pacote: `com.microsoft.rdc.androidx`
2. Versão: `11.0.26101.14394`, código `214394`
3. SDK mínimo: `29`. SDK alvo: `36`.
4. Classe de aplicação: `com.microsoft.windowsapp.WindowsAPP_AndroidApp`
5. Backup permitido declarado: `false`
6. Tráfego comum sem criptografia declarado: `false`
7. Bibliotecas nativas extraídas na instalação: `true`

## Componentes declarados (72 no manifesto decodificado)

1. activity: 39
1. activity-alias: 0
1. service: 17
1. receiver: 13
1. provider: 3

Exportados com valor literal verdadeiro:

1. activity `com.microsoft.identity.client.BrowserTabActivity`
1. activity `com.microsoft.windowsapp.ui.HomeActivity`
1. activity `com.microsoft.a3rdc.ui.activities.SessionActivity`
1. activity `com.microsoft.a3rdc.ui.activities.EditRemoteResourcesActivity`
1. activity `com.microsoft.windowsapp.ui.RdpFileUriLaunchActivity`
1. activity `com.microsoft.windowsapp.ui.ShortcutLauncherActivity`
1. service `com.microsoft.a3rdc.session.KeepAliveService`
1. service `com.google.android.gms.auth.api.signin.RevocationBoundService`
1. service `androidx.work.impl.background.systemjob.SystemJobService`
1. service `com.microsoft.intune.mam.client.notification.MAMNotificationReceiverService`
1. service `com.microsoft.tokenshare.TokenSharingService`
1. receiver `com.google.firebase.iid.FirebaseInstanceIdReceiver`
1. receiver `androidx.work.impl.diagnostics.DiagnosticsReceiver`
1. receiver `androidx.profileinstaller.ProfileInstallReceiver`
1. receiver `com.microsoft.intune.mam.client.service.MAMBackgroundReceiver`

## Permissões declaradas (24)

1. `android.permission.ACCESS_COARSE_LOCATION`
1. `android.permission.ACCESS_DOWNLOAD_MANAGER`
1. `android.permission.ACCESS_FINE_LOCATION`
1. `android.permission.ACCESS_NETWORK_STATE`
1. `android.permission.ACCESS_WIFI_STATE`
1. `android.permission.CAMERA`
1. `android.permission.CREDENTIAL_MANAGER_SET_ORIGIN`
1. `android.permission.FOREGROUND_SERVICE`
1. `android.permission.FOREGROUND_SERVICE_CAMERA`
1. `android.permission.FOREGROUND_SERVICE_DATA_SYNC`
1. `android.permission.INTERNET`
1. `android.permission.MANAGE_EXTERNAL_STORAGE`
1. `android.permission.MODIFY_AUDIO_SETTINGS`
1. `android.permission.NFC`
1. `android.permission.POST_NOTIFICATIONS`
1. `android.permission.RECEIVE_BOOT_COMPLETED`
1. `android.permission.RECORD_AUDIO`
1. `android.permission.USE_BIOMETRIC`
1. `android.permission.USE_FINGERPRINT`
1. `android.permission.WAKE_LOCK`
1. `android.permission.WRITE_EXTERNAL_STORAGE`
1. `com.google.android.c2dm.permission.RECEIVE`
1. `com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE`
1. `com.microsoft.rdc.androidx.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`

## Recursos de hardware e software declarados (14)

1. `android.hardware.bluetooth`
1. `android.hardware.bluetooth_le`
1. `android.hardware.camera`
1. `android.hardware.camera.any`
1. `android.hardware.camera.autofocus`
1. `android.hardware.camera.flash`
1. `android.hardware.faketouch`
1. `android.hardware.location.gps`
1. `android.hardware.microphone`
1. `android.hardware.nfc`
1. `android.hardware.touchscreen`
1. `android.hardware.usb.host`
1. `android.hardware.wifi`
1. `android.software.leanback`

## Pacotes que o aplicativo declara conseguir enxergar

1. `com.azure.authenticator`
1. `com.microsoft.appmanager`
1. `com.microsoft.identity.testuserapp`
1. `com.microsoft.mockauthapp`
1. `com.microsoft.mockcp`
1. `com.microsoft.mockltw`
1. `com.microsoft.windowsintune.companyportal`

## Arquivos dex

1. `classes.dex` com 10984808 bytes
1. `classes3.dex` com 10003624 bytes
1. `classes4.dex` com 4560324 bytes
1. `classes2.dex` com 2444 bytes

## Bibliotecas nativas por arquitetura

### arm64-v8a

1. `lib/arm64-v8a/libRdpAndroidClientCore.so` com 53783344 bytes
1. `lib/arm64-v8a/libOneAuth.so` com 5668728 bytes
1. `lib/arm64-v8a/libmaesdk.so` com 1535344 bytes
1. `lib/arm64-v8a/libc++_shared.so` com 1292904 bytes
1. `lib/arm64-v8a/liborigin.so` com 260488 bytes
1. `lib/arm64-v8a/libandroidx.graphics.path.so` com 10096 bytes

### armeabi-v7a

1. `lib/armeabi-v7a/libRdpAndroidClientCore.so` com 56256960 bytes
1. `lib/armeabi-v7a/libOneAuth.so` com 3988180 bytes
1. `lib/armeabi-v7a/libmaesdk.so` com 1106516 bytes
1. `lib/armeabi-v7a/libc++_shared.so` com 872872 bytes
1. `lib/armeabi-v7a/liborigin.so` com 150848 bytes
1. `lib/armeabi-v7a/libandroidx.graphics.path.so` com 7252 bytes

### x86_64

1. `lib/x86_64/libRdpAndroidClientCore.so` com 59368264 bytes
1. `lib/x86_64/libOneAuth.so` com 5545016 bytes
1. `lib/x86_64/libmaesdk.so` com 1607048 bytes
1. `lib/x86_64/libc++_shared.so` com 1252080 bytes
1. `lib/x86_64/liborigin.so` com 256168 bytes
1. `lib/x86_64/libandroidx.graphics.path.so` com 10760 bytes

## Pacotes de código na árvore descompilada

Contagem de arquivos Java gerados pelo JADX por segundo nível de `com/microsoft`. Arquivo gerado não equivale a classe original, porque classes internas podem virar arquivos separados.

1. `com.microsoft.identity`: 1305
1. `com.microsoft.windowsapp`: 1288
1. `com.microsoft.a3rdc`: 1109
1. `com.microsoft.fluentui`: 1089
1. `com.microsoft.intune`: 781
1. `com.microsoft.authentication`: 215
1. `com.microsoft.common`: 154
1. `com.microsoft.rdp`: 87
1. `com.microsoft.applications`: 80
1. `com.microsoft.tokenshare`: 39
1. `com.microsoft.rdc`: 22
1. `com.microsoft.fluent`: 2
1. `com.microsoft.fluentui_container`: 2
1. `com.microsoft.fluentui_icons`: 2
1. `com.microsoft.aad`: 1
1. `com.microsoft.device`: 1

## Textos por pasta de valores

1. `values`: 1551
1. `values-anydpi`: sem strings.xml
1. `values-da`: 1289
1. `values-de`: 1289
1. `values-en-rGB`: 1324
1. `values-es`: 1289
1. `values-fi`: 1289
1. `values-fr`: 1289
1. `values-h320dp-port`: sem strings.xml
1. `values-h360dp-land`: sem strings.xml
1. `values-h480dp-land`: sem strings.xml
1. `values-h550dp-port`: sem strings.xml
1. `values-h720dp`: sem strings.xml
1. `values-hdpi`: sem strings.xml
1. `values-it`: 1289
1. `values-ja`: 1289
1. `values-land`: sem strings.xml
1. `values-land-night`: sem strings.xml
1. `values-large`: sem strings.xml
1. `values-ldpi`: sem strings.xml
1. `values-ldrtl`: sem strings.xml
1. `values-ldrtl-hdpi`: sem strings.xml
1. `values-ldrtl-mdpi`: sem strings.xml
1. `values-ldrtl-xhdpi`: sem strings.xml
1. `values-ldrtl-xxhdpi`: sem strings.xml
1. `values-ldrtl-xxxhdpi`: sem strings.xml
1. `values-mdpi`: sem strings.xml
1. `values-nb`: 1289
1. `values-night`: sem strings.xml
1. `values-nl`: 1289
1. `values-nodpi`: sem strings.xml
1. `values-pl`: 1289
1. `values-port`: sem strings.xml
1. `values-pt`: 89
1. `values-pt-rBR`: 1375
1. `values-ru`: 1289
1. `values-sv`: 1289
1. `values-sw360dp`: sem strings.xml
1. `values-sw600dp`: 1
1. `values-sw600dp-land`: sem strings.xml
1. `values-sw600dp-port`: sem strings.xml
1. `values-sw720dp`: sem strings.xml
1. `values-sw720dp-land`: sem strings.xml
1. `values-sw720dp-port`: sem strings.xml
1. `values-v30`: sem strings.xml
1. `values-v35`: sem strings.xml
1. `values-w320dp-land`: sem strings.xml
1. `values-w360dp-port`: sem strings.xml
1. `values-w400dp-port`: sem strings.xml
1. `values-w600dp-land`: sem strings.xml
1. `values-watch`: sem strings.xml
1. `values-xhdpi`: sem strings.xml
1. `values-xlarge`: sem strings.xml
1. `values-xxhdpi`: sem strings.xml
1. `values-xxxhdpi`: sem strings.xml
1. `values-zh`: 20
1. `values-zh-rCN`: 1375
1. `values-zh-rTW`: 1395

## Classes com problema na descompilação

1. Arquivos Java com alguma marca de erro: 282
1. Marca `Method not decompiled`: 282
1. Marca `Code decompiled incorrectly`: 179
1. Marca `JADX ERROR`: 109

Lista completa de arquivos com marca de erro:

1. `androidx/activity/FullyDrawnReporterKt$reportWhenComplete$1.java`
1. `androidx/collection/Entries.java`
1. `androidx/collection/Keys.java`
1. `androidx/collection/MutableSetWrapper$iterator$1$iterator$1.java`
1. `androidx/collection/SetWrapper.java`
1. `androidx/collection/Values.java`
1. `androidx/compose/animation/AnimatedVisibilityKt.java`
1. `androidx/compose/animation/core/AnimateAsStateKt$animateValueAsState$3$1.java`
1. `androidx/compose/animation/core/InfiniteTransition$run$1$1.java`
1. `androidx/compose/foundation/AbstractClickableNode$handlePressInteractionRelease$1$1.java`
1. `androidx/compose/foundation/AbstractClickableNode$handlePressInteractionStart$1$1.java`
1. `androidx/compose/foundation/AbstractClickableNode$handlePressInteractionStart$2$1.java`
1. `androidx/compose/foundation/AndroidEdgeEffectOverscrollEffect.java`
1. `androidx/compose/foundation/BasicTooltipKt$handleGestures$1.java`
1. `androidx/compose/foundation/BasicTooltipKt$handleGestures$2.java`
1. `androidx/compose/foundation/BasicTooltipStateImpl$show$2.java`
1. `androidx/compose/foundation/CombinedClickableNode$onClickKeyUpEvent$2.java`
1. `androidx/compose/foundation/MagnifierNode$onAttach$1.java`
1. `androidx/compose/foundation/contextmenu/ContextMenuPopupPositionProviderKt.java`
1. `androidx/compose/foundation/draganddrop/DragAndDropSourceDefaults$DefaultStartDetector$1.java`
1. `androidx/compose/foundation/gestures/AnchoredDraggableKt$animateToWithDecay$2.java`
1. `androidx/compose/foundation/gestures/DragGestureDetectorKt$awaitHorizontalTouchSlopOrCancellation$1.java`
1. `androidx/compose/foundation/gestures/DragGestureDetectorKt$awaitLongPressOrCancellation$2.java`
1. `androidx/compose/foundation/gestures/DragGestureDetectorKt$awaitPointerSlopOrCancellation$1.java`
1. `androidx/compose/foundation/gestures/DragGestureDetectorKt$awaitVerticalTouchSlopOrCancellation$1.java`
1. `androidx/compose/foundation/gestures/DragGestureDetectorKt$detectDragGestures$13.java`
1. `androidx/compose/foundation/gestures/DragGestureDetectorKt$detectHorizontalDragGestures$5.java`
1. `androidx/compose/foundation/gestures/DragGestureDetectorKt$detectVerticalDragGestures$5.java`
1. `androidx/compose/foundation/gestures/DragGestureDetectorKt.java`
1. `androidx/compose/foundation/gestures/DragGestureNode$startListeningForEvents$1.java`
1. `androidx/compose/foundation/gestures/ForEachGestureKt$awaitEachGesture$2.java`
1. `androidx/compose/foundation/gestures/ForEachGestureKt$forEachGesture$1.java`
1. `androidx/compose/foundation/gestures/ForEachGestureKt.java`
1. `androidx/compose/foundation/gestures/MouseWheelScrollingLogic$dispatchMouseWheelScroll$3.java`
1. `androidx/compose/foundation/gestures/MouseWheelScrollingLogic$startReceivingEvents$1.java`
1. `androidx/compose/foundation/gestures/NonTouchScrollingLogicKt$untilNull$1.java`
1. `androidx/compose/foundation/gestures/TapGestureDetectorKt$awaitSecondDown$2.java`
1. `androidx/compose/foundation/gestures/TapGestureDetectorKt$launchAwaitingReset$1.java`
1. `androidx/compose/foundation/gestures/TapGestureDetectorKt$processTapGesture$6.java`
1. `androidx/compose/foundation/gestures/TapGestureDetectorKt$waitForLongPress$2.java`
1. `androidx/compose/foundation/gestures/TapGestureDetectorKt.java`
1. `androidx/compose/foundation/gestures/TrackpadScrollingLogic$dispatchTrackpadScroll$3.java`
1. `androidx/compose/foundation/gestures/TrackpadScrollingLogic$startReceivingEvents$1.java`
1. `androidx/compose/foundation/gestures/TrackpadScrollingLogic.java`
1. `androidx/compose/foundation/gestures/TransformGestureDetectorKt$detectTransformGestures$2.java`
1. `androidx/compose/foundation/gestures/TransformableKt$detectNonTouchGestures$2.java`
1. `androidx/compose/foundation/gestures/TransformableKt.java`
1. `androidx/compose/foundation/gestures/TransformableNode$pointerInputNode$1.java`
1. `androidx/compose/foundation/gestures/UpdatableAnimationState.java`
1. `androidx/compose/foundation/layout/FlowLayoutBuildingBlocks.java`
1. `androidx/compose/foundation/layout/FlowMeasurePolicy.java`
1. `androidx/compose/foundation/lazy/LazyListState.java`
1. `androidx/compose/foundation/lazy/grid/LazyGridState.java`
1. `androidx/compose/foundation/lazy/layout/LazyLayoutItemAnimation$animateAppearance$2.java`
1. `androidx/compose/foundation/lazy/layout/LazyLayoutItemAnimation$animatePlacementDelta$1.java`
1. `androidx/compose/foundation/lazy/layout/LazyLayoutScrollScopeKt.java`
1. `androidx/compose/foundation/lazy/staggeredgrid/LazyStaggeredGridState.java`
1. `androidx/compose/foundation/pager/LazyLayoutPagerKt.java`
1. `androidx/compose/foundation/pager/PagerState.java`
1. `androidx/compose/foundation/relocation/BringIntoViewRequesterImpl.java`
1. `androidx/compose/foundation/style/StyleAnimations$Entry$snapOut$1.java`
1. `androidx/compose/foundation/text/BasicTextFieldKt.java`
1. `androidx/compose/foundation/text/CoreTextFieldKt.java`
1. `androidx/compose/foundation/text/LongPressTextDragObserverKt$detectPreDragGesturesWithObserver$2.java`
1. `androidx/compose/foundation/text/contextmenu/gestures/RightClickGesturesKt$onRightClickDown$2.java`
1. `androidx/compose/foundation/text/contextmenu/gestures/RightClickGesturesKt.java`
1. `androidx/compose/foundation/text/contextmenu/modifier/TextContextMenuGestureNode$tryShowContextMenu$1.java`
1. `androidx/compose/foundation/text/contextmenu/modifier/TextContextMenuToolbarHandlerNode$show$1.java`
1. `androidx/compose/foundation/text/handwriting/StylusHandwritingNode.java`
1. `androidx/compose/foundation/text/input/internal/AndroidTextInputSession_androidKt$platformSpecificTextInputSession$3$2$1.java`
1. `androidx/compose/foundation/text/input/internal/CursorAnimationState$snapToVisibleAndAnimate$2.java`
1. `androidx/compose/foundation/text/input/internal/selection/PressDownGestureKt$detectPressDownGesture$2.java`
1. `androidx/compose/foundation/text/input/internal/selection/TextFieldSelectionState$detectTouchMode$2.java`
1. `androidx/compose/foundation/text/input/internal/selection/TextFieldSelectionStateKt$defaultDetectTextFieldTapGestures$2$1$1.java`
1. `androidx/compose/foundation/text/modifiers/TextAnnotatedStringNode.java`
1. `androidx/compose/foundation/text/selection/SelectionGesturesKt$awaitSelectionGestures$2.java`
1. `androidx/compose/foundation/text/selection/SelectionGesturesKt.java`
1. `androidx/compose/foundation/text/selection/SelectionManager$onClearSelectionRequested$1.java`
1. `androidx/compose/foundation/text/selection/TextFieldSelectionManager$contextMenuAreaModifier$1.java`
1. `androidx/compose/foundation/text/selection/TextFieldSelectionManager$contextMenuAreaModifier$2.java`
1. `androidx/compose/foundation/text/selection/TextFieldSelectionManager$paste$1.java`
1. `androidx/compose/material/AnchoredDraggableState$anchoredDrag$3.java`
1. `androidx/compose/material/DragGestureDetectorCopyKt.java`
1. `androidx/compose/material/ExposedDropdownMenu_androidKt$expandable$1.java`
1. `androidx/compose/material/SwipeableState.java`
1. `androidx/compose/material3/ButtonElevation$animateElevation$2$1.java`
1. `androidx/compose/material3/ExposedDropdownMenuKt$expandable$1.java`
1. `androidx/compose/material3/NavigationDrawerKt.java`
1. `androidx/compose/material3/SliderKt$rangeSliderPressDragModifier$1.java`
1. `androidx/compose/material3/TooltipStateImpl$show$2.java`
1. `androidx/compose/material3/internal/BasicTooltipKt.java`
1. `androidx/compose/material3/internal/BasicTooltipStateImpl$show$2.java`
1. `androidx/compose/material3/internal/DragGestureDetectorCopyKt.java`
1. `androidx/compose/runtime/GapComposer.java`
1. `androidx/compose/runtime/Recomposer$runRecomposeAndApplyChanges$2.java`
1. `androidx/compose/runtime/SnapshotStateKt__SnapshotFlowKt$collectAsState$1$1.java`
1. `androidx/compose/runtime/SnapshotStateKt__SnapshotFlowKt$snapshotFlowImpl$1.java`
1. `androidx/compose/runtime/collection/ScatterSetWrapper.java`
1. `androidx/compose/runtime/external/kotlinx/collections/immutable/implementations/immutableMap/TrieNode.java`
1. `androidx/compose/runtime/internal/RememberEventDispatcher.java`
1. `androidx/compose/runtime/snapshots/SnapshotIdSet.java`
1. `androidx/compose/runtime/tooling/SourceInformationKt.java`
1. `androidx/compose/ui/contentcapture/AndroidContentCaptureManager.java`
1. `androidx/compose/ui/focus/TwoDimensionalFocusSearchKt.java`
1. `androidx/compose/ui/input/nestedscroll/NestedScrollDispatcher.java`
1. `androidx/compose/ui/input/nestedscroll/NestedScrollNode.java`
1. `androidx/compose/ui/input/pointer/PointerInteropFilter_androidKt$motionEventSpy$1.java`
1. `androidx/compose/ui/input/pointer/SuspendingPointerInputModifierNodeImpl$PointerEventHandlerCoroutine$withTimeout$job$1.java`
1. `androidx/compose/ui/node/LayoutNode.java`
1. `androidx/compose/ui/node/NodeChain.java`
1. `androidx/compose/ui/platform/AndroidComposeViewAccessibilityDelegateCompat.java`
1. `androidx/compose/ui/platform/GlobalSnapshotManager$ensureStarted$1.java`
1. `androidx/compose/ui/platform/WindowRecomposer_androidKt$getAnimationScaleFlowFor$1$1$1.java`
1. `androidx/compose/ui/text/font/AsyncFontListLoader.java`
1. `androidx/compose/ui/text/platform/AndroidParagraphIntrinsics.java`
1. `androidx/compose/ui/viewinterop/AndroidViewHolder.java`
1. `androidx/compose/ui/window/AndroidPopup_androidKt$Popup$5$1.java`
1. `androidx/constraintlayout/motion/widget/MotionController.java`
1. `androidx/coordinatorlayout/widget/CoordinatorLayout.java`
1. `androidx/core/provider/SelfDestructiveThread.java`
1. `androidx/core/text/method/LinkMovementMethodCompat.java`
1. `androidx/core/widget/AutoScrollHelper.java`
1. `androidx/datastore/core/DataMigrationInitializer$Companion$runMigrations$2.java`
1. `androidx/datastore/core/SingleProcessDataStore.java`
1. `androidx/datastore/preferences/protobuf/Utf8.java`
1. `androidx/emoji2/viewsintegration/EmojiInputFilter.java`
1. `androidx/exifinterface/media/ExifInterface.java`
1. `androidx/lifecycle/CoroutineLiveData$emitSource$1.java`
1. `androidx/lifecycle/compose/FlowExtKt$collectAsStateWithLifecycle$1$1.java`
1. `androidx/navigation/compose/NavHostKt$NavHost$29$1$1$1.java`
1. `androidx/navigation/compose/NavHostKt$NavHost$29$1.java`
1. `androidx/print/PrintHelper.java`
1. `androidx/recyclerview/widget/GridLayoutManager.java`
1. `androidx/recyclerview/widget/RecyclerView.java`
1. `androidx/room/RoomDatabase.java`
1. `androidx/room/TriggerBasedInvalidationTracker$createFlow$1.java`
1. `androidx/room/TriggerBasedInvalidationTracker$notifyInvalidation$2$invalidatedTableIds$1.java`
1. `androidx/room/TriggerBasedInvalidationTracker$refreshInvalidation$1.java`
1. `androidx/room/TriggerBasedInvalidationTracker$syncTriggers$2$1$1$1.java`
1. `androidx/room/TriggerBasedInvalidationTracker.java`
1. `androidx/room/coroutines/FlowUtil.java`
1. `androidx/room/coroutines/Pool.java`
1. `androidx/transition/Visibility.java`
1. `androidx/window/layout/adapter/sidecar/DistinctElementSidecarCallback.java`
1. `ch/boye/httpclientandroidlib/impl/client/DefaultRequestDirector.java`
1. `ch/boye/httpclientandroidlib/impl/client/cache/AsynchronousValidationRequest.java`
1. `ch/boye/httpclientandroidlib/impl/io/ChunkedInputStream.java`
1. `coil3/compose/AsyncImagePainter$launchJob$1.java`
1. `coil3/intercept/EngineInterceptor.java`
1. `coil3/intercept/EngineInterceptorKt.java`
1. `coil3/util/DrawableUtils.java`
1. `com/google/android/gms/common/api/internal/GoogleApiManager.java`
1. `com/google/android/gms/internal/auth/zzhs.java`
1. `com/google/android/gms/internal/fido/zzhs.java`
1. `com/google/android/material/chip/ChipDrawable.java`
1. `com/google/common/collect/RegularImmutableMap.java`
1. `com/google/common/math/IntMath.java`
1. `com/google/common/util/concurrent/Futures.java`
1. `com/google/common/util/concurrent/UncaughtExceptionHandlers.java`
1. `com/google/firebase/concurrent/SequentialExecutor.java`
1. `com/google/firebase/messaging/FirebaseMessagingService.java`
1. `com/microsoft/a3rdc/desktop/view/PanControl.java`
1. `com/microsoft/a3rdc/rdp/AudioPlayer.java`
1. `com/microsoft/a3rdc/remote_resources/BaseRemoteResourcesManager$updateRemoteResourcesInfo$1.java`
1. `com/microsoft/a3rdc/session/GpuRenderModeState$startConfirmationJob$1.java`
1. `com/microsoft/a3rdc/session/challenges/ChallengePresentHelper.java`
1. `com/microsoft/a3rdc/telemetry/SessionEventCollector.java`
1. `com/microsoft/a3rdc/ui/presenter/BaseResolutionPresenter$delete$1.java`
1. `com/microsoft/authentication/internal/PublicTypeConversionUtils.java`
1. `com/microsoft/common/composable/utils/ComposeUtilsKt.java`
1. `com/microsoft/common/composable/utils/ModifierUtilsKt$pullRefreshWithMouseWheelProtection$2$1.java`
1. `com/microsoft/common/composable/utils/ModifierUtilsKt.java`
1. `com/microsoft/fluentui/actionbar/IndicatorView.java`
1. `com/microsoft/fluentui/compose/SwipeableState.java`
1. `com/microsoft/fluentui/theme/token/FluentIconKt$clickAndLongClick$1$1.java`
1. `com/microsoft/fluentui/tokenized/drawer/DrawerState.java`
1. `com/microsoft/fluentui/tokenized/notification/AnimationBehavior.java`
1. `com/microsoft/fluentui/tokenized/segmentedcontrols/PillKt$PillButton$2.java`
1. `com/microsoft/fluentui/tokenized/tabItem/TabItemKt.java`
1. `com/microsoft/identity/common/java/commands/webapps/WebAppBrokerErrorCode.java`
1. `com/microsoft/intune/core/datastructures/StatefulTaskQueue$queue$1$1$1.java`
1. `com/microsoft/intune/mam/client/app/MAMComponents.java`
1. `com/microsoft/rdp/android/jni/webauthn/WebAuthnGetAssertionOperation.java`
1. `com/microsoft/rdp/android/jni/webauthn/WebAuthnTelemetryInitializer$create$1.java`
1. `com/microsoft/windowsapp/autologoff/AutoLogOffHelper.java`
1. `com/microsoft/windowsapp/branding/repository/BrandingRepository.java`
1. `com/microsoft/windowsapp/common/android/AbstractAsyncEntitiesLoader.java`
1. `com/microsoft/windowsapp/flight/FlightContextProvider$getCurrentMohoroSite$2.java`
1. `com/microsoft/windowsapp/flight/FlightManager$startPeriodicRefresh$1.java`
1. `com/microsoft/windowsapp/flight/provider/ECSRemoteFlightProvider$getRemoteFlights$2.java`
1. `com/microsoft/windowsapp/google/push/FcmTokenManager.java`
1. `com/microsoft/windowsapp/input/initialize/InputModuleInitializer$create$1.java`
1. `com/microsoft/windowsapp/input/touchpad/handler/TouchpadIdleHandler.java`
1. `com/microsoft/windowsapp/model/CloudPCStatesKt.java`
1. `com/microsoft/windowsapp/repository/AccountRepository.java`
1. `com/microsoft/windowsapp/repository/CredentialRepository$saveCredential$1.java`
1. `com/microsoft/windowsapp/repository/GatewayRepository$deleteGateway$1.java`
1. `com/microsoft/windowsapp/repository/GatewayRepository$saveGateway$1.java`
1. `com/microsoft/windowsapp/repository/PinResourceRepository.java`
1. `com/microsoft/windowsapp/timber_adapter/FileLoggingTree.java`
1. `com/microsoft/windowsapp/ui/MainScreenKt.java`
1. `com/microsoft/windowsapp/ui/components/addingdialog/AvatarNavigationDrawerItemKt$AvatarNavigationDrawerItem$2$1$1.java`
1. `com/microsoft/windowsapp/ui/components/devices/DeviceListItemKt.java`
1. `com/microsoft/windowsapp/ui/components/topBar/TopBarKt$Logo$3$1$1.java`
1. `com/microsoft/windowsapp/viewmodel/FeedViewModel.java`
1. `com/microsoft/windowsapp/viewmodel/LeftSheetViewModel.java`
1. `com/microsoft/windowsapp/viewmodel/PinResourceViewModel.java`
1. `com/nimbusds/jose/jwk/source/RefreshAheadCachingJWKSetSource.java`
1. `com/squareup/moshi/ClassJsonAdapter.java`
1. `defpackage/f1.java`
1. `io/reactivex/internal/operators/flowable/BlockingFlowableIterable.java`
1. `io/reactivex/internal/operators/flowable/FlowableDelay.java`
1. `io/reactivex/internal/operators/observable/ObservableBuffer.java`
1. `io/reactivex/internal/operators/observable/ObservableDelay.java`
1. `io/reactivex/observers/TestObserver.java`
1. `io/reactivex/rxjava3/internal/operators/flowable/BlockingFlowableIterable.java`
1. `io/reactivex/rxjava3/internal/operators/flowable/FlowableDelay.java`
1. `io/reactivex/rxjava3/internal/operators/flowable/FlowableDoOnEach.java`
1. `io/reactivex/rxjava3/internal/operators/observable/ObservableDelay.java`
1. `io/reactivex/rxjava3/observers/TestObserver.java`
1. `io/reactivex/rxjava3/subscribers/TestSubscriber.java`
1. `io/reactivex/subscribers/TestSubscriber.java`
1. `kotlin/io/path/PathsKt__PathRecursiveFunctionsKt$copyToRecursively$5$2.java`
1. `kotlin/reflect/jvm/internal/KClassImpl.java`
1. `kotlin/reflect/jvm/internal/impl/descriptors/DescriptorVisibilities.java`
1. `kotlin/reflect/jvm/internal/impl/load/java/AbstractAnnotationTypeQualifierResolver.java`
1. `kotlin/reflect/jvm/internal/impl/load/java/JavaIncompatibilityRulesOverridabilityCondition.java`
1. `kotlin/reflect/jvm/internal/impl/load/java/lazy/types/JavaTypeResolver.java`
1. `kotlin/reflect/jvm/internal/impl/metadata/ProtoBuf.java`
1. `kotlin/reflect/jvm/internal/impl/metadata/jvm/deserialization/JvmProtoBufUtil.java`
1. `kotlin/reflect/jvm/internal/impl/protobuf/CodedInputStream.java`
1. `kotlin/reflect/jvm/internal/impl/protobuf/LiteralByteString.java`
1. `kotlin/reflect/jvm/internal/impl/storage/CancellableSimpleLock.java`
1. `kotlinx/coroutines/DebugKt.java`
1. `kotlinx/coroutines/JobSupport$children$1.java`
1. `kotlinx/coroutines/channels/BroadcastKt$broadcast$2.java`
1. `kotlinx/coroutines/channels/ChannelsKt.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$distinctBy$1.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$filter$1.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$filterIndexed$1.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$filterNotNullTo$3.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$flatMap$1.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$last$1.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$lastOrNull$1.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$map$1.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$mapIndexed$1.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$maxWith$1.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$minWith$1.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$take$1.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$takeWhile$1.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$withIndex$1.java`
1. `kotlinx/coroutines/channels/ChannelsKt__DeprecatedKt$zip$2.java`
1. `kotlinx/coroutines/channels/TickerChannelsKt$fixedDelayTicker$1.java`
1. `kotlinx/coroutines/channels/TickerChannelsKt$fixedPeriodTicker$1.java`
1. `kotlinx/coroutines/flow/FlowKt__ChannelsKt.java`
1. `kotlinx/coroutines/flow/FlowKt__DelayKt$debounceInternal$1.java`
1. `kotlinx/coroutines/flow/FlowKt__EmittersKt$onStart$$inlined$unsafeFlow$1.java`
1. `kotlinx/coroutines/flow/FlowKt__ErrorsKt$retryWhen$$inlined$unsafeFlow$1.java`
1. `kotlinx/coroutines/flow/FlowKt__MergeKt$mapLatest$1.java`
1. `kotlinx/coroutines/flow/FlowKt__ShareKt$launchSharing$1.java`
1. `kotlinx/coroutines/flow/FlowKt__TransformKt$onEach$$inlined$unsafeTransform$1.java`
1. `kotlinx/coroutines/flow/FlowKt__ZipKt$combine$$inlined$combineUnsafe$FlowKt__ZipKt$1.java`
1. `kotlinx/coroutines/flow/StartedWhileSubscribed$command$1.java`
1. `kotlinx/coroutines/flow/StateFlowImpl.java`
1. `kotlinx/coroutines/flow/SubscribedFlowCollector.java`
1. `kotlinx/coroutines/flow/internal/CombineKt$combineInternal$2.java`
1. `kotlinx/coroutines/flow/internal/CombineKt$zipImpl$1$1.java`
1. `kotlinx/coroutines/selects/UnbiasedSelectImplementation.java`
1. `kotlinx/coroutines/selects/WhileSelectKt$whileSelect$1.java`
1. `kotlinx/coroutines/sync/MutexKt$withLock$1.java`
1. `kotlinx/coroutines/sync/SemaphoreKt$withPermit$1.java`
1. `kotlinx/serialization/json/internal/AbstractJsonLexer.java`
1. `okhttp3/internal/http1/Http1ExchangeCodec.java`
1. `okio/PeekSource.java`
1. `org/apache/commons/io/input/Tailer.java`
1. `org/apache/commons/io/output/TeeOutputStream.java`
1. `org/apache/hc/core5/concurrent/BasicFuture.java`
1. `org/apache/hc/core5/http/impl/bootstrap/HttpRequester.java`
1. `org/apache/hc/core5/http/impl/bootstrap/RequestListener.java`
1. `org/xbill/DNS/Message.java`
1. `org/xbill/DNS/Tokenizer.java`
1. `org/xbill/DNS/tools/update.java`
