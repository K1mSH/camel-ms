-- Update module URL to port 8090
UPDATE SYNC_MODULE_TB SET MODULE_URL = 'http://localhost:8090' WHERE MODULE_ID = 'sampleDbSync';
