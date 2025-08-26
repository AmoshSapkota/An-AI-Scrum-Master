import React, { useState } from 'react';
import { Box, Card, CardContent, TextField, Button, Typography, Alert, CircularProgress } from '@mui/material';
import { Psychology } from '@mui/icons-material';

const AIAssistant: React.FC = () => {
  const [question, setQuestion] = useState('');
  const [answer, setAnswer] = useState('');
  const [loading, setLoading] = useState(false);

  const handleAsk = async () => {
    setLoading(true);
    // Mock AI response for MVP
    setTimeout(() => {
      setAnswer(`Based on recent sprint data, I can see that:
      
1. **Current Blockers**: Database connection issues affecting 2 team members
2. **Team Sentiment**: Generally positive (4.2/5 average mood)  
3. **Sprint Progress**: 62% complete with 6 days remaining
4. **Recommendations**: 
   - Address database issues immediately
   - Consider reducing scope by 2 story points
   - Schedule technical discussion for testing environment

*Confidence: 87% | Sources: Daily standup entries, sprint metrics*`);
      setLoading(false);
    }, 2000);
  };

  return (
    <Box>
      <Typography variant="h4" gutterBottom sx={{ display: 'flex', alignItems: 'center' }}>
        <Psychology sx={{ mr: 2, color: 'primary.main' }} />
        AI Assistant
      </Typography>
      
      <Card sx={{ maxWidth: 800, mx: 'auto' }}>
        <CardContent>
          <TextField
            fullWidth
            multiline
            rows={3}
            placeholder="Ask me anything about your sprint, team performance, or blockers..."
            value={question}
            onChange={(e) => setQuestion(e.target.value)}
            sx={{ mb: 2 }}
          />
          <Button 
            variant="contained" 
            onClick={handleAsk}
            disabled={loading || !question.trim()}
            sx={{ mb: 2 }}
          >
            {loading ? <CircularProgress size={24} /> : 'Ask AI'}
          </Button>
          
          {answer && (
            <Alert severity="info" sx={{ mt: 2 }}>
              <Typography variant="body2" component="pre" sx={{ whiteSpace: 'pre-wrap' }}>
                {answer}
              </Typography>
            </Alert>
          )}
        </CardContent>
      </Card>
    </Box>
  );
};

export default AIAssistant;