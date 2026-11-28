# Mobile CAD Architecture & Rebuild Blueprint

> **Source Artifacts Analyzed:**
> - **APK:** [MobileCAD-10.0.0.363-release.apk](file:///c:/Users/Fadi1/Documents/1-%20Antigravity%20Projects/CAD-Mobile/legacy-apk/MobileCAD-10.0.0.363-release.apk) (decompiled into [./decompiled](file:///c:/Users/Fadi1/Documents/1-%20Antigravity%20Projects/CAD-Mobile/decompiled))
> - **User Guide:** [MobileCADAndroid_1.3.0.44,Rev2-inprogress-latest.docx](file:///c:/Users/Fadi1/Documents/1-%20Antigravity%20Projects/CAD-Mobile/reference/Documentation/MobileCADAndroid_1.3.0.44,Rev2-inprogress-latest.docx)
> - **Screenshots:** [./reference/Documentation/pictures](file:///c:/Users/Fadi1/Documents/1-%20Antigravity%20Projects/CAD-Mobile/reference/Documentation/pictures)

---

## 1. Tech Stack

- **Primary Framework:** **Native Android (Java)** — package `com.dn.mobiletab` (`com.DispatchNow.DNMobileTab.*`), `versionName="10.0.0.363"`, `versionCode="100363"`, `minSdkVersion=25` (Android 7.1), `targetSdkVersion=35` / `compileSdkVersion=35` (Android 15).
- **UI & Legacy Support Libraries:** Mix of legacy `android.support.v4` / `v7` (`CoreComponentFactory`) and `androidx` / Kotlin stdlib (`kotlin`), `butterknife` (view binding), `com.DispatchNow.ViewPagerLibrary`, `com.DispatcNow.DropdownSpinnerLibrary`.
- **Hybrid GIS Map:** Embedded Android `WebView` loading [index.html](file:///c:/Users/Fadi1/Documents/1-%20Antigravity%20Projects/CAD-Mobile/decompiled/resources/assets/www/index.html) with **OpenLayers** ([ol.js](file:///c:/Users/Fadi1/Documents/1-%20Antigravity%20Projects/CAD-Mobile/decompiled/resources/assets/build/ol.js)), jQuery, Bootstrap, and FastClick, bridged to Java via `WebAppInterface` (`Android` JS interface).
- **Networking & Messaging:**
  - **RabbitMQ AMQP:** `com.rabbitmq.client` (`RabbitMQConnectionManagerNew`, `RabbitClientConnection`) for real-time CAD transactions.
  - **gRPC / Protobuf:** `io.grpc` (`com.emeres.mmiclient_grpc`, `MMIServiceGrpc`) for chunked media/file uploads and downloads.
  - **XMPP:** `org.jivesoftware.smack` (`XmppManager`) for responder-to-dispatcher and group chat.
  - **SOAP / XML:** `org.ksoap2` (`MSIWebserviceCall`, `MISReportSoapClient`) + `org.simpleframework` for state/federal database queries (MSI) and MIS reports.
  - **HTTP / REST:** `okhttp3`, `retrofit2`, and `com.loopj.android.http.AsyncHttpClient` (`LocationAddress`, `LMRestClient`, `TraccarRestClient`, NextNav).
  - **Serialization:** `com.google.gson` (`TransactionFactory`) for CAD JSON messages.
- **Media, Scanning & Printing:** `com.blikoon.qrcodescanner` (QR/barcode scanning), `com.otaliastudios` (camera), `com.hp.mss.hpprint` (HP Print SDK), `com.webviewtopdf`.

---

## 2. Responder Workflows & Screens

### 2.1 Active Activities (`AndroidManifest.xml`)

| Activity Class | Purpose / Workflow | Manifest Label / String Key |
| :--- | :--- | :--- |
| `ActivityLogin` | **Launcher** (`MAIN`). User/password/role/resource/vehicle login; SOS/Settings access | `app_name` / `page_login` |
| `SplashScreenActivity` | Startup splash & static data bootstrap (`StaticDataLoaderFragment`) | `app_name` |
| `UserSettingActivity` | Server & AVL configuration (RabbitMQ IP, Exchange, RoutingKey, AVL IP/Port, Debug) | `page_settings` |
| `MainActivityEx` | **Main host** (`FragmentHomeEx` dashboard + tab containers for Responses, Map, Units, Queries, SIA, Planned Events, Aware) | `app_name` |
| `QAActivityBase` | Response QA / system messages & incident-specific standard questions (`Show QA` / `Hide QA`) | `resp_ppv_QA` |
| `ActivityQuestionPicker` | Picker for PPV/QA questions | `resp_ppv_QA` |
| `OkCancelActivity` | Confirmation dialog activity | `resp_ppv_QA` |
| `ActivityTransportDestinationPicker` | Hospital / transport destination picker (including SDDH query) | `resp_person_transport_destination_view` |
| `ActivityZonePicker` | Patrol/response zone picker | `resp_person_transport_destination_view` |
| `ActivityShiftPicker` | Shift selection picker | `resp_person_transport_destination_view` |
| `ActivityPhasesPicker` | Phase selection picker | `resp_person_transport_destination_view` |
| `ShiftActivity` | Unit shift details | `page_view_shift_details` |
| `PhasesActivity` | Unit operational phases | `page_view_detalles` |
| `ActivityPriorityZones` | Priority areas / best-route zones | `page_view_route` |
| `ActivitySteps` | Step-by-step workflow / turn-by-turn steps | `app_name` |
| `ActivityProfile` | Responder profile | `app_name` |
| `StopWatch` | Patrol / traffic stop timer (`FragmentStopWatch`) | `page_view_patrol` |
| `ActivityBolo` | BOLO (Be On the Lookout) list & person/vehicle details | `page_bolo_list` |
| `DutyRosterActivity` | Duty roster management (`DutyRosterContainerFragment`) | `duty_roster_label` |
| `ETicketActivity` | Electronic ticketing / citations (`ETicketFragment`, sign/print/PDF/email) | `page_eticket` |
| `MainChatActivity` / `ConversationsActivity` / `ChatActivity` / `ContactSearchActivity` / `NewConversationActivity` | XMPP chat: Logged-on Users, My Groups, Active Conversations, Transcript, Contact Search | `app_name` / `page_chat` |
| `QrCodeActivity` (`com.blikoon.qrcodescanner`) | QR/barcode scanner for Medicare cards & IDs | — |
| `PrintPreview` / `PrintHelp` / `PrintPluginManagerActivity` / `PrintServicePluginInformation` | HP Print SDK activities for printing tickets/reports | `title_activity_print_preview` |
| `ExitApplicationActivity` | Clean logoff/exit (`Theme.NoDisplay`) | — |

### 2.2 Core Responder Workflows (User Guide + Screenshots + Fragments)

1. **Configuration & Login (`UserSettingActivity` → `ActivityLogin` → `MainActivityEx`):**
   - Settings (`LoginScreen.jpg`, protected by `FragmentDlgSettingsPwd` password `"Positron!"` per user guide) configure RabbitMQ (`ServerIP`, `Exchange`, `PublishRoutingKey`, `Exchange Type`, `User`, `Password`) and AVL (`AVLServerIP`, `Port 4123`, `AVL Debug Mode`).
   - Login (`FragmentLoginEx`) captures Username, Password, Role, Resource ID, and optional Vehicle/Radio/GPS ID. If already dispatched, an acknowledgement modal opens directly into **My Responses**.
2. **Persistent Top Toolbar (`MainActivityEx`):**
   - Home icon, `UnitID[UserName]` (e.g., `AMB1[mobile1]`, `AMB7[agent11]`), active response sequence number, incoming SOS alert icon, and clickable **Resource Status** tile (e.g., `RÉPARTI`, `HORS SERVICE - PR`) which triggers `ChangeResourceStatus` + AVL update.
3. **Home Dashboard (`FragmentHomeEx`, `HomeScreen.jpg`):**
   - Grid tiles: **Responses** (with active count badge), **Map**, **My Units**, **Chat**, **Details**, **Transports**, **Proximity**, **SOS**, **Report**, **Create Response (SIA)**, **Queries (Consultations)**, plus **Log Out (Quitter)** and server connection indicator.
4. **Incident / Response Management (`FragmentResponsesView`, `FragmentResponseDetails`):**
   - Filterable response list (`MyResponses.jpg`, `MyResponses2.jpg`: `Mes réponses`, `US ATTENTE`, `US TOUT`, `Tout`) showing type, priority, address, status, and timestamp.
   - Stacked responses display an orange **Assign (`ATTRIBUER`)** button (`ResponseDetails2.jpg`) to switch the active incident.
   - Response Detail tabs: **Details** (`FragmentResponseDetailPageGeneral`), **Notes** (`FragmentResponseDetailPageNotes` — text, voice-to-text dictation, and gRPC media attachments), **Handling Units / Tasks** (`FragmentResponseDetailPageHandlingUnits`, `FragmentResponseDetailPageTasks`), **Persons** (`FragmentResponsePersonDetailPageGeneral` — Medicare QR scan, MSI query, SDDH hospital routing), **Vehicles** (`FragmentResponseVehicleDetailPageGeneral`), **Properties** (`FragmentResponsePropertyDetailPageGeneral`), **Callers** (`FragmentResponseDetailPageCallers`), and **Finalize** (`FragmentResponseDetailPageDisposition`).
5. **GIS Map & Best-Route Navigation (`MapFragment`, `FragmentPanoramap`):**
   - Displays unit GPS arrow, incident pins, dynamic polygons (hot zones, perimeters), and unit popups (`MapIconData.jpg`: lat/lng, hAcc, alt, vAcc).
   - **Best Route** (`BestRoute.jpg`, `BestRoute2.jpg`, `GoToMapFeature.jpg`): `Allez maintenant` → `Arrêter` / `Recalculer` / `Reprendre`.
   - Map layer menu (`MapPopupMenu.jpg`): Toggle Responses, Resources, Dynamic Polygons, Clear All, Refresh.
6. **SOS Alerts (`Screenshot_20260513_130002_Mobile CAD.jpg`):**
   - Incoming modal displays unit, radio ID, GPS, active call (`POL:...`), address, cross streets, dispatch group, station, radio channel, and assigned agents, with **Ignorer** and **Naviguer** actions.
7. **SIA (Self-Initiated Activity), Queries (MSI), Chat & Planned Events:**
   - **SIA** (`FragmentSIA`): Pre-fills unit's current location, validates address via LMS, selects response type, and creates incident.
   - **Queries** (`TabMSIContainerFragment`): Person, Vehicle, Property, and Weapon SOAP queries with QR scan and export-to-response-notes.
   - **Chat** (`MainChatActivity`): XMPP 1:1 and group messaging with presence, delivery/read receipts, and MMI file attachments.

### 2.3 Key UI Labels (`strings.xml` / `values-fr/strings.xml`)

| Resource Key | English (`values/strings.xml`) | French (`values-fr/strings.xml`) |
| :--- | :--- | :--- |
| `app_name` | `Mobile CAD` | `Mobile CAD` |
| `login_label_send` | `Log In` | `Se connecter` |
| `page_call_details` | `Call Details` | `Détails de l'appel` |
| `page_map` | `MAP` | `CARTO` |
| `page_cad_filters` | `My Units` | `MES UNITÉS` |
| `page_chat` | `CHAT` | `CLAVARDAGE` |
| `page_unit_details` | `My Details` | `DÉTAILS` |
| `page_proximity_responses` | `Proximity` | `PROXIMITÉ` |
| `page_sos` | `SOS` | `SOS` |
| `page_create_call` | `SIA` | `CRÉER UNE CARTE` |
| `page_msi` | `Queries` | `CONSULTATIONS` |
| `page_logoff` | `Log out` | `QUITTER` |
| `page_response_detail_general` | `Details` | — |
| `page_response_detail_note` | `Notes` | — |
| `page_response_detail_handling_units` | `Handling Units` | — |
| `page_response_detail_disposition` | `Finalize` | — |
| `page_eticket` | `E-Ticketing` | — |
| `page_bolo` | `BOLO` | — |

---

## 3. Mobile Server API & Data Contracts

### 3.1 Primary CAD Bus: RabbitMQ (AMQP 0-9-1)

- **Connection (`ApplicationBase.java`, `RabbitMQConnectionManagerNew.java`):**
  - **Port:** `5671` (default `prefPort`). TLS is enabled automatically for hostnames (`useSslProtocol()` + hostname verification), disabled for raw IPv4 addresses (`IRabbitConnection.isIpv4Address`).
  - **VHost:** `/` (`ConnectionFactory.DEFAULT_VHOST`).
  - **Heartbeat:** `30s`; Connection/Handshake timeout: `10000ms`; Prefetch: `50`.
  - **Exchange:** `MOBILESERVER` (configurable, type `direct`).
  - **Queue & Consume Routing Key:** Lowercase `client_id` (unique device ID).
  - **Publish Routing Key:** Uppercase `prefPublishRoutingKey` (e.g., `DN-MOBILE1`).
  - **Auth:** AMQP username/password (defaults `mobile` / `mobile`).
- **Serialization (`TransactionFactory.java`):**
  - All CAD messages are **JSON** objects routed by the `"MsgType"` field, serialized/deserialized via **Gson** with custom `DateSerializer` and `JsonDateDeserializer`.
  - Base `Transaction` envelope fields: `AppID` (`"MobileCAD"`), `ApplicationName` (`"MobileCAD"`), `ClientID`, `ResourceName`, `MsgType`, `MsgRef`, `Action` (`int`).
- **Handshake & Login Handshake:**
  1. On AMQP connect (and every `30,000ms` via `HandshakeRunnable` if >30s since last received message), client publishes `Handshake`:
     ```json
     {
       "MsgType": "Handshake",
       "AppID": "MobileCAD",
       "ApplicationName": "MobileCAD",
       "ClientID": "<device_id>",
       "ResourceName": "<unit_id>",
       "ForceLogin": true,
       "LastStaticDataUpdate": "<date>"
     }
     ```
  2. Client publishes `Logon` (extends `ResourceTransaction` → `Transaction`) containing `PrimaryAgent` (`LogonName`, `LogonPassword`), `RoleName`, `ResourceName`, `VehicleName`, `ForceLogin`, `ClientID`, `MapConfiguration`, `UsingPDADevice: false`.
  3. Server responds with `LogonConfirmation` (`Resource`, `ResourceAgent`, `ResourceStatus`, `Agency`, `DGroup`, `AvailableResponseFilterNames`, `AvailableResourceFilterNames`, `AvailableAgentDispatchGroups`, `AvailableAgentStations`) or `LogonFailure` / `TransactionFailure`.
  4. **70+ Registered `MsgType` Contracts** in `TransactionFactory`: `DispatchResource`, `DispatchAcknowledment`, `CreateResponse`, `UpdateResponse`, `DisposeResponse`, `AbandonResponse`, `RecallResponse`, `ResponseDetails`, `ResponseSummary`, `ResponseSelfAssign`, `ProximityResponse`, `AddResponseNote`, `UpdateResponseAffectedPerson`, `UpdateResponseAffectedVehicle`, `UpdateResponseAffectedProperty`, `ChangeResourceStatus`, `SOSTransaction`, `PlannedEventsRequest`, `PlannedEventUpdate`, `UpdateMapHotZones`, `UpdateMapAnnotations`, `BoloTransaction`, `UpdateDutyRoster`, `UpdateStaticData`, etc.

### 3.2 AVL / GPS & Altitude Telemetry

- **Airlink / AVL TCP Socket (`AVLClientController.java`, `AVLClientProtocol.java`, `TcpClient.java`):**
  - Connects via raw TCP to `AVLServerIP` (e.g., `10.250.2.33`) on port `4123`.
  - Uses STX/ETX (`0x02` / `0x03`) and control-char delimited frames (`\b`, `\t`, `\n`, `\r`, `0x04`). Supports server commands: `QP` (Query Position), `DT@<T|F>@<TxId>` (Transmission toggle), `CC@T...` / `CC@D...` (Cadence time/distance), and `UAT@...`.
- **Traccar HTTP (`TraccarRestClient.java`):**
  - Optional HTTP client (`PREF_TRACCAR_ENABLED`), default URL `http://192.168.2.20:5055`.
- **NextNav 3D Altitude (`LocationAddress.java`):**
  - `POST https://api.nextnav.io/plh/v1/get-live-height/`
  - **Headers:** `x-api-key`, `nn-trans-id: 987654321`, `Content-Type: application/json`, `User-Agent: Mobile Cad (https://www.emeres.com)`.
  - **JSON Request:** `appVersion`, `appId`, `deviceId`, `serviceType: "ALT_BAROCAL"`, `phoneModel`, `baroModel`, `xyLocation: { latitude, longitude, accuracy }`, `pressure: { average, variance, count, min, max }`, `timestamp`.
  - **JSON Response:** `result.xyLocation`, `result.hae` (`value`, `accuracy`, `accuracy68/90/95`), `result.hat`.

### 3.3 GIS, Location Manager & Routing (HTTP / JSON)

- **LMS & CommonPlace Base URLs (`LocationAddress.java`):**
  - `http://<prefMapGeoServerIP>:<prefMapGeoAdminPort>/GISAdmin/LMS/` (default `172.18.17.92:80`)
    - `GET GetLocationDetailsFromXYZ?X=<lng>&Y=<lat>&Z=0` → JSON `{ "retVal": { "Response": "...", "StatusCode": "..." } }`
    - `GET GetSuggestionList?Location=<text>&Page=0`
    - `POST FindBestRoute` (form-encoded: `bFastest`, `xOrigin`, `yOrigin`, `xDestination`, `yDestination`, `useGoogleForBestRouting=false`)
  - `http://<prefMapGeoServerIP>:<prefMapGeoAdminPort>/GISAdmin/CommonPlace/`
    - `GET getCategories`, `GET GetAllCommonPlaces`, `GET GetCommonPlacesByCategory?Category=<cat>`
- **Panoramap WMS Tiles (`map.site.js`):**
  - `http://<geoserver>:<geoport>/geoserver/wms` (`LAYERS: <db>:<layerGroup>`, `EPSG:4326`). Also supports `osm` and `bing` (`BING_DEMO_KEY`).

### 3.4 Media Attachments (gRPC), Chat (XMPP) & Database Queries (SOAP)

- **MMI Media Service (`MMIClient.java`, `UploadMediaFile.java`):**
  - Plaintext gRPC (`MMIServiceGrpc`) with `524,288`-byte (`512 KB`) max inbound/chunk size. Streams `FileChunk` via `UploadRequest` and returns `FileIdResponse` (`FileId` + thumbnail) which is attached to CAD notes/chat.
- **XMPP Chat (`XmppManager.java`):**
  - `XMPPTCPConnection` (Smack) handling `Roster` presence, `DeliveryReceipt`, custom `ReadReceipt`, `MultipleAddresses`, and `FileTransferManager`.
- **MSI & MIS Reports (`MSIWebserviceCall.java`, `MISReportSoapClient.java`):**
  - **MSI SOAP:** `http://<MISServerIP>:<MISServerPort>/`, namespace `http://tempuri.org/`, method `ExecuteRequest` with XML payload `XmlRequest` (`QueryPerson`, `QueryVehicle`, `QueryProperty`).
  - **MIS Reports SOAP:** `<MISBaseURL>/Security.asmx` (`IsAvailable`, `SignInExtApp`, `SignOut2`) and `<MISBaseURL>/ReportDetailService.asmx` (`GetDetailReportEx`), namespace `Positron.MIS.WebServices`.

### 3.5 Network Security (`network_security_config.xml`)

- `cleartextTrafficPermitted="true"` (required for internal HTTP GIS/LMS/WMS/SOAP endpoints).
- Custom trust anchors: `system`, `@raw/rabbitmq_ca`, `@raw/emeres_wildcard_2027_june4`.

---

## 4. Hardware & OS Dependencies

| Capability | Android Permissions / APIs Used | Implementation Notes |
| :--- | :--- | :--- |
| **Background GPS & Foreground Service** | `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, `FOREGROUND_SERVICE`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED` | `AVLClientService` & `GPSLocalService` use `LocationManager` + persistent notification channel `GPS_POSITION_BACKGROUND` (`GPS_NOTIF_ID = 1337`). |
| **Barometer / Pressure Sensor** | Android `SensorManager` (`SensorListener`, `PressureListener`) | Feeds barometric pressure stats into NextNav `ALT_BAROCAL` requests for Z-axis/floor altitude. |
| **Notifications & Alert Audio** | `POST_NOTIFICATIONS`, `VIBRATE`, `SYSTEM_ALERT_WINDOW`, `AudioManager` | Custom `.wav`/`.mp3` sounds in `assets/` (`siren.wav`, `highmsg.wav`, `normalmsg.wav`, etc.) for dispatches, SOS, and priority thresholds. |
| **Text-to-Speech & Voice Input** | `android.speech.tts.TextToSpeech` (`TTSManager`), `RECORD_AUDIO` | Reads incoming dispatcher messages aloud in OS locale; long-press note field activates voice-to-text. |
| **Camera & QR Scanning** | `CAMERA`, `android.hardware.camera` | `QrCodeActivity` scans Medicare/ID QR codes; camera/video capture for response notes and chat. |
| **Offline Caching & Storage** | `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_VISUAL_USER_SELECTED`, `MANAGE_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE` | **No SQLite/Room database.** Static CAD reference data is cached in `StaticData.dat` / `StaticData.bak` under `.Data` / `.DNMobile/.Data`, plus `SharedPreferences` and `dnclientsettings.properties.txt`. |
| **Maps SDK** | OpenLayers (`ol.js`) in `WebView` + Google Play Services (`gms`) | `WebView` renders Panoramap WMS, OSM, or Bing tiles; Google Maps app used externally for turn-by-turn if configured. |
| **Printing / PDF** | `com.hp.mss.hpprint`, `com.webviewtopdf`, `FileProvider` | Used by `ETicketActivity` and report export. |
| **Bluetooth** | **None** | No Bluetooth permissions or APIs found in `AndroidManifest.xml` or `DNMobileTab` sources. |

---

## 5. Recommended Cross-Platform Stack

### Recommendation: **Kotlin Multiplatform (KMP)** (with Compose Multiplatform or Native UI)

**Why KMP is the cleanest fit for rebuilding Mobile CAD:**
1. **Direct Protocol Parity Without Fragile Bridges:** This app is not a standard REST/JSON CRUD app—it relies simultaneously on **RabbitMQ AMQP** (persistent TLS socket + 30s heartbeat), **raw TCP AVL** (custom binary/delimited protocol), **XMPP**, **gRPC** (chunked binary streaming), **SOAP/XML**, and **HTTP**. In KMP, Android retains direct access to battle-tested JVM libraries (`amqp-client`, `smack`, `grpc-kotlin`/`grpc-java`, `okhttp`) while sharing all CAD `DataContracts` (70+ models), state machines, and business logic in Kotlin `commonMain`, with clean `expect/actual` bindings for iOS (`CocoaAsyncSocket`/NWConnection, `gRPC-Swift`, etc.).
2. **Background Location & Foreground Service Reliability:** First-responder AVL tracking requires rock-solid Android Foreground Services (`ACCESS_BACKGROUND_LOCATION` + WakeLock + barometer sensor) and iOS background location modes (`CLLocationManager` + `CMAltimeter`). KMP lets you write native OS lifecycle/service code without fighting a JS bridge when the app is backgrounded or killed.
3. **Self-Signed / Custom CA & Cleartext Support:** Internal agency servers (`rabbitmq_ca`, `emeres_wildcard_2027_june4`, internal HTTP `GISAdmin`) are straightforward to configure natively in Android `network_security_config.xml` and iOS `NSAppTransportSecurity` / `URLSession` delegates.

### Comparison with Alternatives

- **React Native (Expo):** *Runner-up* — **only recommended if you introduce a Backend-for-Frontend (BFF) gateway** (e.g., translating RabbitMQ, XMPP, SOAP, and TCP AVL into WebSockets + REST/JSON). Without a BFF, Expo Go cannot run AMQP/XMPP/gRPC/raw TCP or Android foreground AVL services, forcing you into Expo Prebuild (`expo-dev-client`) and writing/maintaining 5+ custom native Swift/Kotlin TurboModules.
- **Capacitor:** **Not recommended.** While the existing map uses a WebView (`ol.js`), the rest of the app is heavy real-time dispatch state, multi-tab forms, background GPS/barometer telemetry, TTS, and 4 binary/socket protocols. Wrapping that in Capacitor would still require writing native Android/iOS plugins for almost every non-UI subsystem while degrading form/list responsiveness.
