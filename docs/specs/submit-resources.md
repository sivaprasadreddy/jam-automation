# Submit Resources UseCase

Once logged in, user will be redirected to Home page.
In Home page, show "Submit Resources" form with a textarea (max length: 4000 chars). 
In one form submission, user can submit multiple resources (URLs) optionally with description for each resource. 
After submitting the form, show a success message and redirect user to Home page.
Store the submitted information with the following info:

Table: raw_messages:
- id: auto-generated primary key
- source_id: JAMWEB
- source_type: JAMWEB
- external_id: UUID-generated
- raw_payload: { "text": "actual message content", "submittedBy": loginUserId, "submittedAt": "2023-01-01T00:00:00Z"}
- content_payload: { "text": "actual message content", "submittedBy": loginUserId, "submittedAt": "2023-01-01T00:00:00Z"}
- discovered_at: "timestamp"
- published_at: null

**source_type** is an enumeration of possible values: JAMWEB, TELEGRAM, SLACK, RSS, WEB_SEARCH.

After saving the submitted information, publish the following event:
**ResourcesRawMessageSavedEvent:**
- rawMessageId (primary key of raw_messages table)
- sourceId
- sourceType
- externalId

Create a Spring Modulith Event listener to listen to **ResourcesRawMessageSavedEvent** and just log the event information.

Place all the code related to "raw_messages" table in "dev.sivalabs.jam.discovery.resources" package.

Place all the code related to submitting resources in "dev.sivalabs.jam.discovery.jamweb" package.

Add logging to know what is happening in the workflow. 