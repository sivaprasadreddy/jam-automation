# Process Raw Messages UseCase

In the **ResourcesRawMessageSavedEvent** listener, we will process the submitted raw message.

- Get content_payload JSON based on rawMessageId and extract "text"
- Using Spring AI, process "text" to extract one or more IdentifiedResource(url, resource_type, notes(optional)) as StructuredOutput.
- resource_type can be one of the following: "ARTICLE", "VIDEO", "OTHER".
- If no IdentifiedResource is extracted, log a warning and skip processing.
- Process each IdentifiedResource:
  - Check for duplicate URL and if it is a duplicate, skip processing.
  - Save the following data in resource_candidates table:
    - id: auto-generated primary key
    - raw_message_id
    - url
    - resource_type
    - notes(optional)
  - Once saved, publish **ResourceCandidateSavedEvent** event with the following information:
    - resourceCandidateId (primary key of resource_candidates table)
    - rawMessageId
    - url
    - resourceType
    - notes(optional)

Add logging to know what is happening in the workflow. 
