import { request } from './request'

export interface StudyPlan {
  id: number
  title: string
  description: string
  start_date: string
  end_date: string
  tasks_count: number
  completed_count: number
}

export interface PlanTask {
  id: number
  plan_id: number
  title: string
  type: string
  status: 'pending' | 'in_progress' | 'completed'
  due_time: string
}

export const getStudyPlans = (params?: { page?: number; page_size?: number; status?: string }) =>
  request.get('/plans', { params })

export const getStudyPlan = (id: number) =>
  request.get(`/plans/${id}`)

export const createStudyPlan = (data: Partial<StudyPlan>) =>
  request.post('/plans', data)

export const updateStudyPlan = (id: number, data: Partial<StudyPlan>) =>
  request.put(`/plans/${id}`, data)

export const deleteStudyPlan = (id: number) =>
  request.delete(`/plans/${id}`)

export const getPlanTasks = (planId: number) =>
  request.get(`/plans/${planId}/tasks`)
