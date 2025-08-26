import React from 'react';
import { Card, CardContent, Typography, Chip, Box } from '@mui/material';

const TeamHealthCard: React.FC = () => {
  return (
    <Card>
      <CardContent>
        <Typography variant="h6" gutterBottom>Team Health</Typography>
        <Box sx={{ display: 'flex', flexDirection: 'column', gap: 1 }}>
          <Box sx={{ display: 'flex', justifyContent: 'space-between' }}>
            <Typography variant="body2">Mood:</Typography>
            <Chip label="Good (4.2/5)" color="success" size="small" />
          </Box>
          <Box sx={{ display: 'flex', justifyContent: 'space-between' }}>
            <Typography variant="body2">Confidence:</Typography>
            <Chip label="Medium (3.8/5)" color="warning" size="small" />
          </Box>
          <Box sx={{ display: 'flex', justifyContent: 'space-between' }}>
            <Typography variant="body2">Blockers:</Typography>
            <Chip label="2 Active" color="error" size="small" />
          </Box>
        </Box>
      </CardContent>
    </Card>
  );
};

export default TeamHealthCard;