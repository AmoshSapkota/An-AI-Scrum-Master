import React from 'react';
import { Card, CardContent, Typography, LinearProgress, Box } from '@mui/material';
import { SprintMetrics } from '../types/sprint';

interface SprintProgressCardProps {
  metrics: SprintMetrics | null;
}

const SprintProgressCard: React.FC<SprintProgressCardProps> = ({ metrics }) => {
  if (!metrics) return null;

  return (
    <Card>
      <CardContent>
        <Typography variant="h6" gutterBottom>Sprint Progress</Typography>
        <Box sx={{ mb: 2 }}>
          <LinearProgress 
            variant="determinate" 
            value={metrics.progressPercentage} 
            sx={{ height: 10, borderRadius: 5 }}
          />
          <Typography variant="body2" sx={{ mt: 1 }}>
            {metrics.completedStoryPoints} / {metrics.totalStoryPoints} points completed
          </Typography>
        </Box>
        <Typography variant="body2" color="text.secondary">
          {metrics.remainingDays} days remaining • Velocity: {metrics.teamVelocity}
        </Typography>
      </CardContent>
    </Card>
  );
};

export default SprintProgressCard;