import type { PermissionState, PluginListenerHandle } from '@capacitor/core';
export type NotificationType = 'incoming' | 'inProgress' | 'missed';
export type NotificationResponse = 'tap' | 'answer' | 'decline' | 'terminate' | 'hold' | 'mute' | 'switchSession';
export interface NotificationPermissionStatus {
    notifications: PermissionState;
}
export interface FullScreenIntentPermissionStatus {
    fullScreenIntent: PermissionState;
}
export interface IncomingPhoneCallNotificationSettings {
    icon: string;
    picture: string;
    callWaiting: boolean;
    declineButtonText: string;
    declineButtonColor: string;
    answerButtonText: string;
    answerButtonColor: string;
    terminateAndAnswerButtonText: string;
    terminateAndAnswerButtonColor: string;
    terminateButtonText: string;
    terminateButtonColor: string;
    declineCallWaitingButtonText: string;
    declineCallWaitingButtonColor: string;
    holdButtonText: string;
    holdButtonColor: string;
    holdAndAnswerButtonText: string;
    holdAndAnswerButtonColor: string;
    fullScreenBackgroundColor: string;
    fullScreenCallingNameColor: string;
    fullScreenCallingNumberColor: string;
    /** Android full-screen phone icon color at rest. Default: #202124. */
    fullScreenPhoneIconColor: string;
    /** Fixed phone icon color while dragging left to decline. Default: #FFFFFF. */
    fullScreenDeclinePhoneIconColor: string;
    /** Fixed phone icon color while dragging right to answer. Default: #FFFFFF. */
    fullScreenAnswerPhoneIconColor: string;
    color: string;
    duration: number;
    channelName: string;
    channelDescription: string;
    callingName: string;
    callingNumber: string;
}
export interface CallInProgressNotificationSettings {
    icon: string;
    picture: string;
    terminateButtonText: string;
    terminateButtonColor: string;
    holdButtonText: string;
    holdButtonColor: string;
    muteButtonText: string;
    muteButtonColor: string;
    switchSessionButtonText: string;
    switchSessionButtonColor: string;
    sessionCount: number;
    color: string;
    duration: number;
    channelName: string;
    channelDescription: string;
    callingName: string;
    callingNumber: string;
}
export interface GlobalNotificationSettings {
    incoming?: Partial<IncomingPhoneCallNotificationSettings>;
    inProgress?: Partial<CallInProgressNotificationSettings>;
}
export interface PhoneCallNotificationPlugin {
    setGlobalNotificationSettings(settings: GlobalNotificationSettings): Promise<void>;
    showIncomingPhoneCallNotification(data?: Partial<IncomingPhoneCallNotificationSettings>): Promise<void>;
    showCallInProgressNotification(data?: Partial<CallInProgressNotificationSettings>): Promise<void>;
    hideIncomingPhoneCallNotification(): Promise<void>;
    hideCallInProgressNotification(): Promise<void>;
    hideAll(): Promise<void>;
    checkNotificationsPermission(): Promise<NotificationPermissionStatus>;
    requestNotificationsPermission(): Promise<NotificationPermissionStatus>;
    checkFullScreenIntentPermission(): Promise<FullScreenIntentPermissionStatus>;
    openFullScreenIntentSettings(): Promise<void>;
    addListener(eventName: 'response', listenerFunc: (data: {
        response: NotificationResponse;
    }) => void): Promise<PluginListenerHandle>;
    removeAllListeners(): Promise<void>;
}
