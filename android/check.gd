extends Node
# Test build only. No billing flow can be opened here.
var client: BillingClient
var movie: RewardedAd
var video_state := "test_load"
var billing_state := "test_load"
var loading := false
var callbacks := RewardedAdLoadCallback.new()
var starter := OnInitializationCompleteListener.new()

func probe() -> void:
	if loading or OS.get_name() != "Android" or not OS.is_debug_build():
		return
	loading = true
	print("ROOM_TEST plugin check")
	client = BillingClient.new()
	add_child(client)
	client.connected.connect(func() -> void:
		client.query_product_details(PackedStringArray(["no_ads","good_hands"]),BillingClient.ProductType.INAPP))
	client.connect_error.connect(func(code:int,_reason:String) -> void: billing_state = "test_error"; print("Billing ",code))
	client.query_product_details_response.connect(func(data:Dictionary) -> void:
		print("Test query ",data.get("response_code",-1))
		billing_state = "test_ok" if data.get("response_code",-1) == 0 else "test_error")
	client.start_connection()
	var config := RequestConfiguration.new()
	config.max_ad_content_rating = RequestConfiguration.MAX_AD_CONTENT_RATING_G
	config.tag_for_child_directed_treatment = RequestConfiguration.TagForChildDirectedTreatment.TRUE
	MobileAds.set_request_configuration(config)
	starter.on_initialization_complete = _ads_ready
	MobileAds.initialize(starter)
	get_tree().create_timer(40.0).timeout.connect(_timeout)

func _timeout() -> void:
	if billing_state=="test_load":billing_state="test_error"
	if video_state=="test_load":video_state="test_error"

func _ads_ready(_status:InitializationStatus) -> void:
	if not is_inside_tree() or video_state!="test_load":return
	print("ROOM_TEST video service started")
	callbacks.on_ad_loaded = func(ad:RewardedAd) -> void:
		movie = ad
		print("ROOM_TEST video ready")
		movie.full_screen_content_callback.on_ad_showed_full_screen_content = func() -> void: print("ROOM_TEST video playing")
		video_state = "test_watch"
	callbacks.on_ad_failed_to_load = func(_error:LoadAdError) -> void:
		video_state = "test_error"
		print("ROOM_TEST no video")
	RewardedAdLoader.new().load("ca-app-pub-3940256099942544/5224354917",AdRequest.new(),callbacks)

func show_test() -> void:
	if movie and video_state == "test_watch":
		video_state = "test_ok"
		movie.show()

func _exit_tree() -> void:
	if movie: movie.destroy()
	if client: client.end_connection()
