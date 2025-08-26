import React from 'react';
import { AppBar, Toolbar, Typography, Button, Box } from '@mui/material';
import { Link, useLocation } from 'react-router-dom';
import {
  Dashboard as DashboardIcon,
  Assignment as SprintIcon,
  Group as TeamIcon,
  Psychology as AIIcon,
} from '@mui/icons-material';

/**
 * Main navigation bar for the AI Scrum Master application.
 * 
 * Provides consistent navigation across all pages with active state highlighting.
 */
const Navigation: React.FC = () => {
  const location = useLocation();

  const navigationItems = [
    { path: '/', label: 'Dashboard', icon: <DashboardIcon /> },
    { path: '/sprints', label: 'Sprint Management', icon: <SprintIcon /> },
    { path: '/team', label: 'Team Insights', icon: <TeamIcon /> },
    { path: '/ai-assistant', label: 'AI Assistant', icon: <AIIcon /> },
  ];

  return (
    <AppBar position="static" elevation={2}>
      <Toolbar>
        <Typography variant="h6" component="div" sx={{ flexGrow: 0, mr: 4 }}>
          🤖 AI Scrum Master
        </Typography>
        
        <Box sx={{ display: 'flex', gap: 2 }}>
          {navigationItems.map((item) => {
            const isActive = location.pathname === item.path;
            return (
              <Button
                key={item.path}
                component={Link}
                to={item.path}
                color="inherit"
                startIcon={item.icon}
                sx={{
                  backgroundColor: isActive ? 'rgba(255, 255, 255, 0.1)' : 'transparent',
                  borderRadius: 1,
                  px: 2,
                  '&:hover': {
                    backgroundColor: 'rgba(255, 255, 255, 0.2)',
                  },
                }}
              >
                {item.label}
              </Button>
            );
          })}
        </Box>
        
        {/* User info placeholder - can be expanded later */}
        <Box sx={{ flexGrow: 1 }} />
        <Typography variant="body2" color="inherit" sx={{ opacity: 0.8 }}>
          MVP v1.0
        </Typography>
      </Toolbar>
    </AppBar>
  );
};

export default Navigation;