import React from 'react';
import { Typography, Box, Alert } from '@mui/material';

const SprintManagement: React.FC = () => {
  return (
    <Box>
      <Typography variant="h4" gutterBottom>Sprint Management</Typography>
      <Alert severity="info">
        Sprint management features coming soon! This will include sprint creation, 
        user story management, and team member assignments.
      </Alert>
    </Box>
  );
};

export default SprintManagement;