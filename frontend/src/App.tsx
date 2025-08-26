import React from 'react';
import { BrowserRouter as Router, Routes, Route } from 'react-router-dom';
import { ThemeProvider, createTheme } from '@mui/material/styles';
import { CssBaseline, Container } from '@mui/material';
import { LocalizationProvider } from '@mui/x-date-pickers';
import { AdapterDateFns } from '@mui/x-date-pickers/AdapterDateFns';

// Page imports
import Dashboard from './pages/Dashboard';
import SprintManagement from './pages/SprintManagement';
import TeamInsights from './pages/TeamInsights';
import AIAssistant from './pages/AIAssistant';

// Component imports
import Navigation from './components/Navigation';

/**
 * Main App component for AI Scrum Master dashboard.
 * 
 * Provides routing, theming, and global providers for:
 * - Material-UI components and styling
 * - Date picker functionality
 * - React Router for navigation
 */

// Custom theme for professional look
const theme = createTheme({
  palette: {
    mode: 'light',
    primary: {
      main: '#1976d2', // Professional blue
      dark: '#115293',
    },
    secondary: {
      main: '#dc004e', // Accent red for alerts/blockers
    },
    background: {
      default: '#f5f5f5',
      paper: '#ffffff',
    },
  },
  typography: {
    fontFamily: '"Roboto", "Helvetica", "Arial", sans-serif',
    h4: {
      fontWeight: 600,
    },
    h6: {
      fontWeight: 500,
    },
  },
  components: {
    MuiCard: {
      styleOverrides: {
        root: {
          boxShadow: '0 2px 8px rgba(0,0,0,0.1)',
          borderRadius: 8,
        },
      },
    },
    MuiButton: {
      styleOverrides: {
        root: {
          textTransform: 'none', // Disable ALL_CAPS buttons
        },
      },
    },
  },
});

function App() {
  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <LocalizationProvider dateAdapter={AdapterDateFns}>
        <Router>
          <Navigation />
          <Container maxWidth="xl" sx={{ mt: 4, mb: 4 }}>
            <Routes>
              <Route path="/" element={<Dashboard />} />
              <Route path="/sprints" element={<SprintManagement />} />
              <Route path="/team" element={<TeamInsights />} />
              <Route path="/ai-assistant" element={<AIAssistant />} />
            </Routes>
          </Container>
        </Router>
      </LocalizationProvider>
    </ThemeProvider>
  );
}

export default App;