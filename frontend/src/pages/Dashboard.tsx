import React, { useState, useEffect } from 'react';
import {
  Grid,
  Card,
  CardContent,
  Typography,
  Box,
  LinearProgress,
  Chip,
  Alert,
} from '@mui/material';
import {
  TrendingUp,
  Warning,
  CheckCircle,
  Schedule,
} from '@mui/icons-material';

// Type imports
import { Sprint, SprintMetrics, BurndownChartData } from '../types/sprint';

// Component imports
import BurndownChart from '../components/BurndownChart';
import SprintProgressCard from '../components/SprintProgressCard';
import TeamHealthCard from '../components/TeamHealthCard';

/**
 * Main Dashboard component displaying sprint overview and key metrics.
 * 
 * Features:
 * - Current sprint progress with burndown chart
 * - Team health indicators with AI-detected risks
 * - Recent blocker alerts and recommendations
 * - Key performance metrics and velocity tracking
 */
const Dashboard: React.FC = () => {
  const [currentSprint, setCurrentSprint] = useState<Sprint | null>(null);
  const [sprintMetrics, setSprintMetrics] = useState<SprintMetrics | null>(null);
  const [burndownData, setBurndownData] = useState<BurndownChartData[]>([]);
  const [loading, setLoading] = useState(true);
  const [aiAlerts, setAiAlerts] = useState<string[]>([]);

  // Mock data for MVP demonstration
  useEffect(() => {
    const fetchDashboardData = async () => {
      setLoading(true);
      
      // Simulate API calls with mock data
      setTimeout(() => {
        const mockSprint: Sprint = {
          id: 1,
          name: 'Sprint 24.1 - User Authentication',
          goal: 'Complete user authentication system and improve dashboard UX',
          startDate: '2024-01-08',
          endDate: '2024-01-22',
          status: 'ACTIVE' as any,
          totalStoryPoints: 34,
          completedStoryPoints: 21,
        };

        const mockMetrics: SprintMetrics = {
          totalStories: 8,
          completedStories: 5,
          blockedStories: 1,
          totalStoryPoints: 34,
          completedStoryPoints: 21,
          progressPercentage: 61.8,
          remainingDays: 6,
          teamVelocity: 28,
          riskLevel: 'MEDIUM' as any,
        };

        const mockBurndown: BurndownChartData[] = [
          { date: '2024-01-08', idealProgress: 0, actualProgress: 0, remainingPoints: 34 },
          { date: '2024-01-09', idealProgress: 2.4, actualProgress: 3, remainingPoints: 31 },
          { date: '2024-01-10', idealProgress: 4.8, actualProgress: 8, remainingPoints: 26 },
          { date: '2024-01-11', idealProgress: 7.2, actualProgress: 12, remainingPoints: 22 },
          { date: '2024-01-12', idealProgress: 9.6, actualProgress: 15, remainingPoints: 19 },
          { date: '2024-01-15', idealProgress: 12, actualProgress: 18, remainingPoints: 16 },
          { date: '2024-01-16', idealProgress: 14.4, actualProgress: 21, remainingPoints: 13 },
        ];

        const mockAlerts = [
          'AI detected potential blocker: Database connection issues mentioned in 2 standup entries',
          'Team velocity is 15% below average - consider sprint scope adjustment',
          'Sarah mentioned testing environment issues 3 days in a row - needs escalation',
        ];

        setCurrentSprint(mockSprint);
        setSprintMetrics(mockMetrics);
        setBurndownData(mockBurndown);
        setAiAlerts(mockAlerts);
        setLoading(false);
      }, 1000); // Simulate network delay
    };

    fetchDashboardData();
  }, []);

  if (loading) {
    return (
      <Box sx={{ width: '100%', mt: 4 }}>
        <LinearProgress />
        <Typography variant="body1" sx={{ mt: 2, textAlign: 'center' }}>
          Loading dashboard data...
        </Typography>
      </Box>
    );
  }

  return (
    <Box>
      {/* Page Header */}
      <Box sx={{ mb: 4 }}>
        <Typography variant="h4" gutterBottom>
          Sprint Dashboard
        </Typography>
        <Typography variant="body1" color="text.secondary">
          AI-powered insights for your current sprint progress
        </Typography>
      </Box>

      {/* AI Alerts Section */}
      {aiAlerts.length > 0 && (
        <Box sx={{ mb: 4 }}>
          <Typography variant="h6" gutterBottom sx={{ display: 'flex', alignItems: 'center' }}>
            <Warning sx={{ mr: 1, color: 'warning.main' }} />
            AI Detected Issues
          </Typography>
          {aiAlerts.map((alert, index) => (
            <Alert key={index} severity="warning" sx={{ mb: 1 }}>
              {alert}
            </Alert>
          ))}
        </Box>
      )}

      <Grid container spacing={3}>
        {/* Sprint Overview */}
        <Grid item xs={12} md={8}>
          <Card>
            <CardContent>
              <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2 }}>
                <Typography variant="h6">
                  {currentSprint?.name}
                </Typography>
                <Chip 
                  label={currentSprint?.status} 
                  color="primary" 
                  variant="outlined"
                  icon={<Schedule />}
                />
              </Box>
              <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
                {currentSprint?.goal}
              </Typography>
              <BurndownChart data={burndownData} />
            </CardContent>
          </Card>
        </Grid>

        {/* Sprint Metrics */}
        <Grid item xs={12} md={4}>
          <Grid container spacing={2}>
            <Grid item xs={12}>
              <SprintProgressCard metrics={sprintMetrics} />
            </Grid>
            <Grid item xs={12}>
              <TeamHealthCard />
            </Grid>
          </Grid>
        </Grid>

        {/* Quick Stats */}
        <Grid item xs={12}>
          <Grid container spacing={2}>
            <Grid item xs={12} sm={6} md={3}>
              <Card>
                <CardContent>
                  <Box sx={{ display: 'flex', alignItems: 'center' }}>
                    <CheckCircle sx={{ color: 'success.main', mr: 2 }} />
                    <Box>
                      <Typography variant="h4">
                        {sprintMetrics?.completedStories}
                      </Typography>
                      <Typography variant="body2" color="text.secondary">
                        Stories Completed
                      </Typography>
                    </Box>
                  </Box>
                </CardContent>
              </Card>
            </Grid>

            <Grid item xs={12} sm={6} md={3}>
              <Card>
                <CardContent>
                  <Box sx={{ display: 'flex', alignItems: 'center' }}>
                    <Warning sx={{ color: 'warning.main', mr: 2 }} />
                    <Box>
                      <Typography variant="h4">
                        {sprintMetrics?.blockedStories}
                      </Typography>
                      <Typography variant="body2" color="text.secondary">
                        Blocked Stories
                      </Typography>
                    </Box>
                  </Box>
                </CardContent>
              </Card>
            </Grid>

            <Grid item xs={12} sm={6} md={3}>
              <Card>
                <CardContent>
                  <Box sx={{ display: 'flex', alignItems: 'center' }}>
                    <TrendingUp sx={{ color: 'info.main', mr: 2 }} />
                    <Box>
                      <Typography variant="h4">
                        {sprintMetrics?.teamVelocity}
                      </Typography>
                      <Typography variant="body2" color="text.secondary">
                        Team Velocity
                      </Typography>
                    </Box>
                  </Box>
                </CardContent>
              </Card>
            </Grid>

            <Grid item xs={12} sm={6} md={3}>
              <Card>
                <CardContent>
                  <Box sx={{ display: 'flex', alignItems: 'center' }}>
                    <Schedule sx={{ color: 'secondary.main', mr: 2 }} />
                    <Box>
                      <Typography variant="h4">
                        {sprintMetrics?.remainingDays}
                      </Typography>
                      <Typography variant="body2" color="text.secondary">
                        Days Remaining
                      </Typography>
                    </Box>
                  </Box>
                </CardContent>
              </Card>
            </Grid>
          </Grid>
        </Grid>
      </Grid>
    </Box>
  );
};

export default Dashboard;