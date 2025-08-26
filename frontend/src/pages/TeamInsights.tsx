import React from 'react';
import { Typography, Box, Alert } from '@mui/material';

const TeamInsights: React.FC = () => {
  return (
    <Box>
      <Typography variant="h4" gutterBottom>Team Insights</Typography>
      <Alert severity="info">
        Team insights and performance analytics coming soon! This will show individual 
        team member metrics, sentiment trends, and collaboration patterns.
      </Alert>
    </Box>
  );
};

export default TeamInsights;