export const paths = { trainer: '/trainer', learner: '/learner' } as const
export type Role = keyof typeof paths

