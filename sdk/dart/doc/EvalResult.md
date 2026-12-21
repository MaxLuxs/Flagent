# flagent_client.model.EvalResult

## Load the model package
```dart
import 'package:flagent_client/api.dart';
```

## Properties
Name | Type | Description | Notes
------------ | ------------- | ------------- | -------------
**flagID** | **int** |  | [optional] 
**flagKey** | **String** |  | [optional] 
**flagSnapshotID** | **int** |  | [optional] 
**flagTags** | **BuiltList&lt;String&gt;** |  | [optional] 
**segmentID** | **int** |  | [optional] 
**variantID** | **int** |  | [optional] 
**variantKey** | **String** |  | [optional] 
**variantAttachment** | [**BuiltMap&lt;String, JsonObject&gt;**](JsonObject.md) |  | [optional] 
**evalContext** | [**EvalContext**](EvalContext.md) |  | [optional] 
**timestamp** | **int** | Evaluation time as Unix epoch milliseconds | [optional] 
**evalDebugLog** | [**EvalDebugLog**](EvalDebugLog.md) |  | [optional] 

[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)


